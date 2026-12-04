#!/usr/bin/env python3
"""Fetch OpenList contributions into a local review file before curating a release."""

import base64
import json
import re
from pathlib import Path
from urllib.error import URLError
from urllib.parse import quote, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener

BASE = "https://pan.freefeng.icu"
PROJECT_ROOT = "/lanzou/Myapp"
LOG_DIR = "/single entry/cloud/日志"
PLACE_DIR = "/single entry/cloud/place_catalog"
OUTPUT = Path(__file__).resolve().parents[1] / "tmp" / "community-candidates.json"
LOG_NAME = re.compile(r"tag-(?:corrections-\d+-[a-f0-9]{8}|aliases-[a-f0-9]{64})\.json")
PLACE_NAME = re.compile(r"place-(restaurant|tea_drink|supermarket|bakery)-([a-zA-Z0-9_-]{3,340})\.json")
MAX_BYTES = 512_000


class HttpsRedirects(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, msg, headers, newurl):
        if request.has_header("Authorization") or not is_https(newurl):
            raise URLError("Unexpected redirect")
        return super().redirect_request(request, fp, code, msg, headers, newurl)


def is_https(url):
    address = urlsplit(url)
    return address.scheme == "https" and address.hostname and not address.username and not address.password


def read_json(url, payload=None, session=None):
    if not is_https(url):
        raise ValueError("Expected HTTPS")
    data = json.dumps(payload, ensure_ascii=False).encode() if payload is not None else None
    headers = {"User-Agent": "single-entry-community-release-review"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    if session:
        if urlsplit(url).netloc != urlsplit(BASE).netloc:
            raise ValueError("Session belongs to the OpenList host")
        headers["Authorization"] = session
    with OPENER.open(Request(url, data=data, headers=headers), timeout=25) as response:
        body = response.read(MAX_BYTES + 1)
    if len(body) > MAX_BYTES:
        raise ValueError("Cloud response exceeded the review limit")
    return json.loads(body.decode("utf-8-sig"))


def api(endpoint, payload, session=None):
    reply = read_json(BASE + endpoint, payload, session)
    if reply.get("code") != 200:
        raise ValueError(f"OpenList {endpoint} returned code {reply.get('code')}")
    return reply["data"]


def list_files(path, session):
    size = 200
    for page in range(1, 26):
        data = api("/api/fs/list", {"path": path, "password": "", "page": page,
                                    "per_page": size, "refresh": False}, session)
        files = data.get("content") or []
        yield from (file["name"] for file in files if not file.get("is_dir"))
        if len(files) < size or page * size >= data.get("total", float("inf")):
            return
    raise ValueError("Cloud listing exceeds the review limit")


def read_log(name, session):
    path = f"{LOG_DIR}/{name}"
    metadata = api("/api/fs/get", {"path": path, "password": ""}, session)
    proxy = BASE + "/p" + quote(PROJECT_ROOT + path)
    if metadata.get("sign"):
        proxy += "?sign=" + quote(metadata["sign"], safe="")
    for target in [proxy, metadata.get("raw_url", "")]:
        try:
            log = read_json(target)
            if log.get("kind") in {"tag-corrections", "tag-alias-suggestions"}:
                return log
        except (OSError, ValueError):
            continue
    raise ValueError("Could not read a contribution log")


def suggest_tags(log):
    legacy = log.get("schemaVersion") == 1 and log["kind"] == "tag-corrections"
    records = log.get("records" if legacy else "suggestions", [])
    for item in records:
        targets = item.get("afterCategories", []) if legacy else [item.get("categoryId")]
        item_type = item.get("entryType")
        word = " ".join(item.get("title" if legacy else "keyword", "").split())
        if len(targets) != 1 or item_type not in {"expense", "income"} or not isinstance(targets[0], str):
            continue
        if not 2 <= len(word) <= 32 or not any(char.isalpha() for char in word):
            continue
        invalid_chars = any(not (char.isalnum() or char in " +－-") for char in word)
        if invalid_chars or re.search(r"[0-9]{5,}|密码|验证码|手机号|身份证|住址|微信号|账户|账号|私钥|secret|password", word, re.I):
            continue
        yield (item_type, targets[0], word)


def decode_place(file_name):
    match = PLACE_NAME.fullmatch(file_name)
    if not match:
        return None
    kind, encoded = match.groups()
    try:
        name = base64.urlsafe_b64decode(encoded + "=" * (-len(encoded) % 4)).decode().strip()
    except ValueError:
        return None
    if not 1 <= len(name) <= 80 or not name.isprintable() or name in {"家", "我家", "宿舍", "学校", "公司", "办公室"}:
        return None
    return (kind, name)


def main():
    session = api("/api/auth/login", {"username": "myapp", "password": ""})["token"]
    tags = set()
    unread = 0
    for name in list_files(LOG_DIR, session):
        if not LOG_NAME.fullmatch(name):
            continue
        try:
            tags.update(suggest_tags(read_log(name, session)))
        except (OSError, ValueError):
            unread += 1
    places = {place for name in list_files(PLACE_DIR, session) if (place := decode_place(name))}
    result = {
        "tagCandidates": [{"entryType": entry_type, "categoryId": category, "keyword": keyword}
                          for entry_type, category, keyword in sorted(tags)],
        "placeCandidates": [{"kind": kind, "name": name} for kind, name in sorted(places)],
        "unreadLogFiles": unread,
    }
    OUTPUT.parent.mkdir(exist_ok=True)
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{len(tags)} tag candidates, {len(places)} place candidates, {unread} unread logs")
    print(OUTPUT)
    return int(unread > 0)


OPENER = build_opener(HttpsRedirects())
if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, ValueError) as error:
        raise SystemExit(f"OpenList review failed: {type(error).__name__}") from None
