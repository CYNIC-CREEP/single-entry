#!/usr/bin/env python3
"""Read or resolve one OpenList feedback record by its exact upload ID."""

import argparse
import json
import os
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from urllib.parse import quote, urlsplit

BASE = "https://pan.freefeng.icu"
PROJECT_ROOT = "/lanzou/Myapp"
FEEDBACK_DIR = "/single entry/cloud/反馈"
MAX_BYTES = 512_000
BACKUP_ROOT = Path(__file__).resolve().parents[1] / "tmp" / "feedback-reviews"
UPLOAD_ID = re.compile(r"[0-9]{1,20}-[0-9a-fA-F]{8}")
STATUS_FIELDS = ("status", "feedbackStatus", "processingStatus", "state")
COMPLETION_FLAGS = ("completed", "isCompleted", "resolved", "handled", "processed", "done")
STATUS_ALIASES = {
    **dict.fromkeys(("pending", "pending_review", "open", "new", "待处理", "待审核"), "pending"),
    **dict.fromkeys(("processing", "in_progress", "inprogress", "处理中", "正在处理"), "processing"),
    **dict.fromkeys((
        "completed", "complete", "processed", "done", "resolved", "finished", "closed",
        "已完成", "已解决", "已处理", "完成", "解决", "处理完成", "处理完毕",
    ), "completed"),
    **dict.fromkeys(("deleted", "已删除"), "deleted"),
}


class ReviewError(ValueError):
    pass


def is_legacy_record(record):
    return (
        record.get("schemaVersion") == 1
        and record.get("kind") == "problem-feedback"
        and type(record.get("createdAt")) is int
        and isinstance(record.get("issues"), list)
    )


def feedback_path(upload_id):
    if not UPLOAD_ID.fullmatch(upload_id):
        raise ReviewError("请填写反馈的完整上传 ID")
    return f"{FEEDBACK_DIR}/problem-{upload_id}.json"


def review_status(record):
    states = [str(record[field]).strip().lower().replace(" ", "_").replace("-", "_")
              for field in STATUS_FIELDS
              if record.get(field) is not None and str(record[field]).strip()]
    if any(state not in STATUS_ALIASES for state in states):
        raise ReviewError("反馈状态无法识别")
    states = {STATUS_ALIASES[state] for state in states}
    flags = [record.get(key) for key in COMPLETION_FLAGS]
    if "deleted" in states:
        return "deleted"
    if "completed" in states or any(
        flag is True or isinstance(flag, str) and flag.lower() == "true" for flag in flags
    ):
        return "completed"
    if "processing" in states:
        return "processing"
    if "pending" in states or any(flag is False for flag in flags) or is_legacy_record(record):
        return "pending"
    return "unknown"


def parse_record(raw, upload_id):
    try:
        record = json.loads(raw)
    except (UnicodeError, ValueError) as error:
        raise ReviewError("反馈文件内容无法解析") from error
    if (not isinstance(record, dict) or
            record.get("kind", "") not in ("", "problem-feedback")):
        raise ReviewError("云端反馈与请求的上传 ID 不匹配")
    remote_id = record.get("uploadId")
    if remote_id != upload_id and not (remote_id is None and is_legacy_record(record)):
        raise ReviewError("云端反馈与请求的上传 ID 不匹配")
    return record


def curl_request(method, url, headers=None, data=None):
    address = urlsplit(url)
    if (address.scheme != "https" or not address.hostname or
            address.username is not None or address.password is not None):
        raise ReviewError("反馈服务需要使用 HTTPS")
    headers = headers or {}
    if "Authorization" in headers and address.netloc != urlsplit(BASE).netloc:
        raise ReviewError("项目会话只用于 OpenList API")
    if any("\r" in value or "\n" in value for value in headers.values()):
        raise ReviewError("反馈服务返回了无效的会话")
    config = [f"url = {json.dumps(url)}", f'request = "{method}"']
    config.extend("header = " + json.dumps(f"{name}: {value}") for name, value in headers.items())
    if data is not None:
        config.append("data-binary = " + json.dumps(data, ensure_ascii=False))
    cmd = [
        "curl.exe" if os.name == "nt" else "curl", "--disable", "--silent", "--fail",
        "--ipv4", "--tls-max", "1.2", "--http1.1", "--proto", "=https",
        "--max-time", "22", "--max-filesize", str(MAX_BYTES), "--config", "-",
    ]
    if method == "GET" and "Authorization" not in headers:
        cmd.extend(("--location", "--proto-redir", "=https"))
    try:
        result = subprocess.run(cmd, input=("\n".join(config) + "\n").encode("utf-8"),
                                capture_output=True, timeout=25)
    except (OSError, subprocess.TimeoutExpired) as error:
        raise ReviewError("无法连接反馈服务，请检查 curl 和网络") from error
    if result.returncode or len(result.stdout) > MAX_BYTES:
        raise ReviewError(f"反馈服务传输失败（curl {result.returncode}）")
    return result.stdout


class OpenListReviewClient:
    def __init__(self):
        login = self._api("/api/auth/login", {"username": "myapp", "password": ""})
        self._token = login.get("data", {}).get("token")
        if not isinstance(self._token, str) or not self._token or any(c.isspace() for c in self._token):
            raise ReviewError("反馈服务返回了无效的会话")

    def _api(self, endpoint, payload, method="POST", headers=None, token=None):
        request_headers = {"Content-Type": "application/json; charset=utf-8", **(headers or {})}
        if token is not None:
            request_headers["Authorization"] = token
        data = json.dumps(payload, ensure_ascii=False, allow_nan=False)
        if len(data.encode("utf-8")) > MAX_BYTES:
            raise ReviewError("反馈文件超过大小限制")
        try:
            response = json.loads(curl_request(method, BASE + endpoint, request_headers, data))
        except (UnicodeError, json.JSONDecodeError) as error:
            raise ReviewError("OpenList 返回了无法读取的响应") from error
        code = response.get("code") if isinstance(response, dict) else None
        if code != 200:
            detail = f"（{code}）" if type(code) is int else ""
            raise ReviewError("OpenList 未确认操作" + detail)
        return response

    def read(self, upload_id):
        path = feedback_path(upload_id)
        metadata = self._api("/api/fs/get", {"path": path, "password": ""}, token=self._token).get("data")
        if not isinstance(metadata, dict):
            raise ReviewError("无法读取反馈文件信息")
        proxy = BASE + "/p" + quote(PROJECT_ROOT + path)
        if metadata.get("sign"):
            proxy += "?sign=" + quote(metadata["sign"], safe="")
        # Keep the same read path as the app. A broken proxy response can fall back to the provider.
        for url in (proxy, metadata.get("raw_url")):
            if isinstance(url, str) and url:
                try:
                    raw = curl_request("GET", url, headers={"Cache-Control": "no-cache"})
                    parse_record(raw, upload_id)
                    return raw
                except ReviewError:
                    continue
        raise ReviewError("无法读取指定的反馈原文")

    def write(self, upload_id, record):
        self._api("/api/fs/put", record, method="PUT", token=self._token, headers={
            "File-Path": quote(feedback_path(upload_id)),
            "As-Task": "false",
            "Overwrite": "true",
        })

    def refresh(self):
        self._api("/api/fs/list", {
            "path": FEEDBACK_DIR, "password": "", "page": 1, "per_page": 30, "refresh": True,
        }, token=self._token)


def store_original(backup_root, upload_id, raw):
    folder = backup_root / upload_id
    folder.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=folder, suffix="-before.json", delete=False) as backup:
        backup.write(raw)
    return Path(backup.name)


def review_feedback(client, upload_id, action, resolution=None, *, backup_root=BACKUP_ROOT, pause=time.sleep):
    feedback_path(upload_id)
    if action not in ("read", "resolve"):
        raise ReviewError("未知的反馈处理操作")
    if action == "resolve" and not (resolution and resolution.strip()):
        raise ReviewError("完成反馈时请填写处理说明")
    raw = client.read(upload_id)
    current = parse_record(raw, upload_id)
    status = review_status(current)
    if status == "deleted":
        raise ReviewError("这条反馈已删除")
    if status == "unknown":
        raise ReviewError("当前记录缺少处理状态")
    if status == "completed" or (action == "read" and status == "processing"):
        return current, False
    if action == "resolve" and status != "processing":
        raise ReviewError("请先打开反馈正文，再将已核验的反馈标记为已解决")
    if action == "read":
        intended = dict(current, status="processing")
    else:
        intended = dict(current, status="completed", resolution=resolution.strip(),
                        completedAt=time.time_ns() // 1_000_000)

    backup = store_original(backup_root, upload_id, raw)
    client.refresh()
    if parse_record(client.read(upload_id), upload_id) != current:
        raise ReviewError("云端反馈在核对期间已变更，请重新打开")
    try:
        client.write(upload_id, intended)
    except ReviewError as error:
        # A timeout can occur after a successful write. Check the result without retrying the write.
        write_error = error
    else:
        write_error = None
    for attempt in range(4):
        if attempt:
            pause(2)
        try:
            client.refresh()
            actual = client.read(upload_id)
            returned = parse_record(actual, upload_id)
        except ReviewError:
            continue
        if returned == intended:
            after = backup.with_name(backup.name.removesuffix("-before.json") + "-after.json")
            after.write_bytes(actual)
            return returned, True
        if returned != current:
            raise ReviewError("回读发现其他修改，请重新打开反馈核对")
    if write_error is not None:
        raise ReviewError(f"{write_error}，回读未确认状态更新") from write_error
    raise ReviewError("云端回读未确认待写入的状态")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    subcommands = parser.add_subparsers(dest="action", required=True)
    read = subcommands.add_parser("read", help="打开一条反馈，待处理时标为处理中")
    read.add_argument("upload_id")
    resolve = subcommands.add_parser("resolve", help="核验完成后关闭一条反馈")
    resolve.add_argument("upload_id")
    resolve.add_argument("--resolution", required=True, help="处理说明")
    args = parser.parse_args()
    feedback_path(args.upload_id)
    result, changed = review_feedback(OpenListReviewClient(), args.upload_id, args.action,
                                      getattr(args, "resolution", None))
    output = {"uploadId": args.upload_id, "status": review_status(result), "updated": changed}
    if args.action == "read":
        issues = result.get("issues")
        output["issues"] = [
            {"text": issue.get("text", "") if isinstance(issue.get("text"), str) else "",
             "attachments": len(issue["images"]) if isinstance(issue.get("images"), list) else 0}
            for issue in (issues if isinstance(issues, list) else []) if isinstance(issue, dict)
        ]
    sys.stdout.reconfigure(encoding="utf-8")
    print(json.dumps(output, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except ReviewError as error:
        raise SystemExit(str(error)) from None
    except (OSError, ValueError):
        raise SystemExit("反馈处理失败，已有本地备份可供核对") from None
