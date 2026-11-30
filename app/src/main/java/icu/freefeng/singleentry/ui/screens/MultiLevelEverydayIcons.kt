package icu.freefeng.singleentry.ui.screens

import android.graphics.Paint as AndroidPaint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas

/** Semantic drawings for the large everyday groups that used to share generic placeholders. */
internal val everydaySemanticLeafKinds = setOf(
    "fruit_peach","fruit_orange","fruit_pear","fruit_melon","fruit_dragon","fruit_kiwi","fruit_green_grapes","fruit_pineapple","fruit_jackfruit",
    "fresh_lemon","fresh_durian","fresh_tomato","fresh_eggplant","fresh_deli","fresh_greens","fresh_chili",
    "fresh_cabbage","fresh_lettuce","fresh_youcai","fresh_water_spinach","fresh_celery","fresh_chive","fresh_shiitake","fresh_mushroom","fresh_enoki","fresh_tofu","fresh_yuba","fresh_tofu_sheet","fresh_other",
    "meat_pork","meat_beef","meat_lamb","meat_belly","meat_brisket","meat_chop","meat_chicken","meat_duck",
    "groceries_cheese","groceries_rice_bag","groceries_noodle_bundle","groceries_oats","groceries_sesame","groceries_white_vinegar","groceries_tissue_box","groceries_flour","groceries_pot_lid","groceries_food_tongs","groceries_storage_rack","groceries_beer","groceries_bottled_drink","groceries_other_use",
    "home_hair_mask","home_softener","home_laundry_pods","home_utility_knife","home_tape","home_gloves","home_condom","home_special","home_other","home_other_tool",
    "home_plate","home_dish","home_stove","home_scraper","home_cutlery","home_sticker",
    "home_mouthwash","home_handsoap","home_facewash","home_makeup_remover","home_laundry_liquid","home_disinfectant","home_collar_cleaner","home_roll_paper","home_tissue","home_kitchen_paper","home_wet_wipe","home_mop","home_broom","home_dustpan","home_cloth","home_steel_wool","home_toilet_brush","home_storage_box","home_storage_bin","home_hanger","home_drying_rack","home_hook","home_screwdriver","home_wrench","home_bedsheet","home_duvet_cover","home_cushion","home_bucket_basin","home_umbrella","home_eye_mask","home_cutting_board","home_spatula","home_ladle","home_skimmer","home_peeler",
    "housing_rent","housing_mortgage","housing_heating","housing_property","housing_garbage","housing_other",
    "housing_carpet","housing_light_repair","housing_curtain","housing_screen",
    "fashion_coat","fashion_trench","fashion_sweater","fashion_hoodie","fashion_tshirt","fashion_shirt","fashion_blouse","fashion_nightdress","fashion_vest","fashion_pajamas","fashion_down_coat","fashion_shoes","fashion_haircut","fashion_hairdye","fashion_manicure","fashion_nail_polish","fashion_beauty","fashion_sneaker","fashion_leather_shoe","fashion_sandal","fashion_slipper","fashion_cleanser","fashion_lotion","fashion_cream","fashion_eyecream","fashion_serum","fashion_shaving_foam","fashion_foundation","fashion_eyeshadow","fashion_costume",
    "travel_highspeed","travel_train","travel_plane","travel_coach","travel_ship","travel_ferry","travel_taxi","travel_ride","travel_rental","travel_bus","travel_metro","travel_bus_card","travel_metro_card","travel_bicycle","travel_scooter","travel_fuel","travel_charge","travel_carwash","travel_parking","travel_toll","travel_etc","travel_inspection","travel_repair","travel_service","travel_change_fee","travel_refund_fee","travel_hotel","travel_homestay","travel_hostel","travel_ticket","travel_cablecar","travel_ferris","travel_waterpark","travel_souvenir","travel_local","travel_dutyfree","travel_group","travel_luggage",
    "digital_phone","digital_tablet","digital_laptop","digital_camera","digital_camcorder","digital_headphones","digital_charger","digital_cable","digital_powerbank","digital_wireless","digital_phone_case","digital_tablet_case","digital_phone_film","digital_computer_film","digital_fan","digital_keyboard","digital_mouse","digital_mousepad","digital_monitor","digital_phone_stand","digital_tablet_stand","digital_computer_stand","digital_speaker","digital_microphone","digital_soundcard","digital_drive","digital_external_drive","digital_usb","digital_tf","digital_reader","digital_usbcase","digital_ink","digital_toner","digital_a4_paper","digital_photo_paper","digital_label_paper","digital_printhead","digital_carcharger","digital_dock","digital_phonefee","digital_signal","digital_broadband","digital_router","digital_network","digital_watch","digital_band","digital_watch_strap","digital_vr","digital_gimbal","digital_accessory",
    "health_registration","health_doctor","health_checkup","health_vaccine","health_tooth","health_cold","health_stomach","health_fever","health_cough","health_eye","health_bandage","health_iodine","health_roll","health_mask","health_swab","health_supplement","health_bone","health_vitamin","health_fishoil","health_protein","health_tuina","health_acupuncture","health_cupping","health_therapy","health_massage","health_gym","health_trainer","health_yoga","health_dumbbell","health_kit",
    "social_red_packet","social_blessing_packet","social_gift_money","social_envelope","social_condolence","social_host_meal","social_family_meal","social_friend_meal","social_team","social_wedding","social_longevity","social_baby","social_graduation","social_birthday_gift","social_wedding_gift","social_souvenir","social_flowers","social_chat"
)

internal fun DrawScope.drawEverydaySemanticLeafIcon(kind: String, accent: Color, ink: Color) {
    val p = EverydayIconPainter(this, accent, ink)
    when {
        kind.startsWith("travel_") -> p.travel(kind.removePrefix("travel_"))
        kind.startsWith("digital_") -> p.digital(kind.removePrefix("digital_"))
        kind.startsWith("health_") -> p.health(kind.removePrefix("health_"))
        kind.startsWith("fashion_") -> p.fashion(kind.removePrefix("fashion_"))
        kind.startsWith("home_") -> p.home(kind.removePrefix("home_"))
        kind.startsWith("groceries_") -> p.groceries(kind.removePrefix("groceries_"))
        kind.startsWith("fruit_") -> p.fruit(kind.removePrefix("fruit_"))
        kind.startsWith("fresh_") -> p.fresh(kind.removePrefix("fresh_"))
        kind.startsWith("housing_") -> p.housing(kind.removePrefix("housing_"))
        kind.startsWith("meat_") -> p.meat(kind.removePrefix("meat_"))
        kind.startsWith("social_") -> p.social(kind.removePrefix("social_"))
    }
}

private class EverydayIconPainter(
    private val scope: DrawScope,
    private val accent: Color,
    private val ink: Color
) {
    private val pale = accent.copy(alpha = .30f)
    private val u = scope.size.minDimension / 24f
    private val ox = (scope.size.width - scope.size.minDimension) / 2f
    private val oy = (scope.size.height - scope.size.minDimension) / 2f
    private fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
    private fun s(w: Float, h: Float) = Size(w * u, h * u)
    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.48f) =
        scope.drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
    private fun circle(x: Float, y: Float, r: Float, color: Color = accent, stroke: Boolean = false) =
        scope.drawMarkerDisc(color, r * u, p(x, y), ink, if (stroke) categoryMarkerStroke(u) else null)
    private fun rect(x: Float, y: Float, w: Float, h: Float, color: Color = pale, radius: Float = 1.4f, stroke: Boolean = false) =
        scope.drawMarkerTile(color, p(x, y), s(w, h), CornerRadius(radius * u), ink, if (stroke) categoryMarkerStroke(u) else null)
    private fun arc(start: Float, sweep: Float, x: Float, y: Float, w: Float, h: Float, color: Color = ink, width: Float = 1.3f) =
        scope.drawArc(color, start, sweep, false, p(x, y), s(w, h), style = Stroke(width * u, cap = StrokeCap.Round))
    private fun text(
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int = android.graphics.Color.rgb(52, 62, 70)
    ) {
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textAlign = AndroidPaint.Align.CENTER
            textSize = size * u; typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        scope.drawContext.canvas.nativeCanvas.drawText(value, p(x, y).x, p(x, y).y, paint)
    }
    private fun path(fill: Color = pale, block: Path.() -> Unit) {
        val value = Path().apply(block)
        scope.drawPath(value, fill); scope.drawPath(value, ink, style = categoryMarkerStroke(u))
    }

    private fun Path.start(x: Float, y: Float) = p(x, y).let { moveTo(it.x, it.y) }
    private fun Path.edge(x: Float, y: Float) = p(x, y).let { lineTo(it.x, it.y) }
    private fun Path.curve(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        val first = p(x1, y1)
        val second = p(x2, y2)
        val end = p(x3, y3)
        cubicTo(first.x, first.y, second.x, second.y, end.x, end.y)
    }

    fun travel(kind: String) = when (kind) {
        "highspeed" -> highSpeedTrain()
        "train", "metro" -> train(kind)
        "plane" -> { path { moveTo(p(3f,13f).x,p(3f,13f).y);lineTo(p(10f,11f).x,p(10f,11f).y);lineTo(p(13f,3f).x,p(13f,3f).y);lineTo(p(16f,4f).x,p(16f,4f).y);lineTo(p(15f,11f).x,p(15f,11f).y);lineTo(p(21f,14f).x,p(21f,14f).y);lineTo(p(20f,17f).x,p(20f,17f).y);lineTo(p(14f,15f).x,p(14f,15f).y);lineTo(p(10f,21f).x,p(10f,21f).y);lineTo(p(8f,20f).x,p(8f,20f).y);lineTo(p(10f,14f).x,p(10f,14f).y);close() } }
        "coach", "bus" -> bus(kind == "coach")
        "bus_card", "metro_card" -> transitCard(kind == "metro_card")
        "ship", "ferry" -> ship(kind == "ferry")
        "taxi", "ride", "rental" -> car(kind)
        "bicycle" -> bicycle(false)
        "scooter" -> bicycle(true)
        "fuel" -> { rect(6f,4f,10f,17f,pale,2f,true);rect(8f,6f,6f,5f,accent.copy(alpha=.35f),.7f,true);line(16f,8f,20f,11f);line(20f,11f,20f,18f);circle(12f,16f,2f,accent.copy(alpha=.35f)); }
        "charge" -> { rect(7f,3f,10f,18f,pale,2f,true);path(accent){moveTo(p(13f,5f).x,p(13f,5f).y);lineTo(p(9f,13f).x,p(9f,13f).y);lineTo(p(13f,13f).x,p(13f,13f).y);lineTo(p(11f,19f).x,p(11f,19f).y);lineTo(p(17f,10f).x,p(17f,10f).y);lineTo(p(13f,10f).x,p(13f,10f).y);close()} }
        "carwash" -> { car("ride"); repeat(3){i->line(6f+i*5f,2f,5f+i*5f,5f,Color(0xFF66B9D6),1.6f)} }
        "parking" -> { rect(4f,3f,16f,18f,Color.Transparent,2f,true);text("P",12f,17f,12f) }
        "toll", "etc" -> { line(3f,8f,21f,8f,accent,2f);line(6f,8f,6f,21f);line(18f,8f,18f,21f);rect(8f,4f,8f,6f,pale,1f,true);if(kind=="etc") text("ETC",12f,8.5f,3.4f) else {circle(12f,15f,3f,pale,true);text("¥",12f,17f,5f)} }
        "inspection" -> { car("ride");circle(18f,7f,4f,Color(0xFFF8FAFC),true);line(16f,7f,17.5f,8.5f,accent,1.8f);line(17.5f,8.5f,20.5f,5.5f,accent,1.8f) }
        "repair", "service" -> { car("ride");line(5f,20f,18f,7f,accent,2.2f);circle(5f,20f,2f,pale,true);if(kind=="service") circle(18f,7f,2.5f,pale,true); Unit }
        "change_fee" -> {
            ticket(false)
            arc(205f,245f,5f,2f,14f,14f,accent,1.8f)
            path(accent){moveTo(p(18f,4f).x,p(18f,4f).y);lineTo(p(21f,8f).x,p(21f,8f).y);lineTo(p(16f,8f).x,p(16f,8f).y);close()}
            line(11f,10f,16f,10f,ink,.9f);line(11f,14f,15f,14f,ink,.9f)
        }
        "refund_fee" -> {
            ticket(false)
            circle(16.5f,15.5f,3.2f,Color(0xFFF8FAFC),true);text("¥",16.5f,17.2f,4.2f)
            arc(30f,230f,2.5f,1.5f,14f,14f,accent,1.8f)
            path(accent){moveTo(p(4f,4.5f).x,p(4f,4.5f).y);lineTo(p(8f,2.5f).x,p(8f,2.5f).y);lineTo(p(7f,7.5f).x,p(7f,7.5f).y);close()}
        }
        "hotel" -> building("H", 4)
        "homestay" -> house(false)
        "hostel" -> { house(true);line(7f,13f,17f,13f);line(12f,9f,12f,18f) }
        "ticket" -> ticket(false)
        "cablecar" -> { line(3f,4f,21f,8f,ink,1.5f);line(12f,6f,12f,10f);rect(7f,10f,10f,9f,pale,2f,true);line(9f,13f,15f,13f,accent) }
        "ferris" -> { circle(12f,11f,8f,Color.Transparent,true);circle(12f,11f,1.4f,accent);repeat(6){i->val a=Math.toRadians(i*60.0);val x=12f+(kotlin.math.cos(a)*8f).toFloat();val y=11f+(kotlin.math.sin(a)*8f).toFloat();circle(x,y,1.2f,pale,true);line(12f,11f,x,y,accent,.8f)};line(12f,12f,7f,22f);line(12f,12f,17f,22f) }
        "waterpark" -> { repeat(3){i->arc(190f,155f,3f+i*6f,13f,7f,5f,Color(0xFF54AFCB),1.6f)};path(accent.copy(alpha=.35f)){moveTo(p(5f,4f).x,p(5f,4f).y);cubicTo(p(17f,5f).x,p(17f,5f).y,p(8f,15f).x,p(8f,15f).y,p(19f,13f).x,p(19f,13f).y);lineTo(p(19f,17f).x,p(19f,17f).y);cubicTo(p(4f,20f).x,p(4f,20f).y,p(17f,8f).x,p(17f,8f).y,p(5f,8f).x,p(5f,8f).y);close()} }
        "souvenir" -> { rect(5f,7f,14f,13f,pale,2f,true);arc(180f,180f,8f,3f,8f,8f,accent);circle(12f,13f,3f,accent.copy(alpha=.35f));text("★",12f,15f,5f) }
        "local" -> { rect(5f,9f,14f,11f,pale,2f,true);line(5f,12f,19f,12f,accent);arc(180f,180f,8f,4f,8f,8f);circle(9f,16f,1f,accent);circle(15f,16f,1f,accent) }
        "dutyfree" -> { rect(5f,7f,14f,13f,pale,2f,true);arc(180f,180f,8f,3f,8f,8f,accent);text("免",12f,16f,6f) }
        "group" -> { circle(8f,8f,3f,pale,true);circle(16f,8f,3f,pale,true);arc(180f,180f,3f,12f,10f,9f,accent,1.6f);arc(180f,180f,11f,12f,10f,9f,accent,1.6f) }
        else -> { rect(5f,6f,14f,15f,pale,3f,true);arc(180f,180f,8f,2f,8f,8f,accent);line(12f,8f,12f,19f);repeat(2){i->circle(8f+i*8f,21f,1f,ink)} }
    }

    fun social(kind: String) = when (kind) {
        "red_packet" -> { rect(5f,3f,14f,19f,Color(0xFFE96363).copy(alpha=.78f),2f,true);path(Color(0xFFFFD77A).copy(alpha=.5f)){moveTo(p(5f,7f).x,p(5f,7f).y);lineTo(p(12f,12f).x,p(12f,12f).y);lineTo(p(19f,7f).x,p(19f,7f).y);close()};circle(12f,15f,3f,Color(0xFFFFD77A));text("¥",12f,17f,5f) }
        "blessing_packet" -> { rect(4f,4f,16f,17f,Color(0xFFE85F66).copy(alpha=.82f),2.5f,true);path(Color(0xFFFFD27A)){moveTo(p(12f,17f).x,p(12f,17f).y);cubicTo(p(5f,12f).x,p(5f,12f).y,p(9f,8f).x,p(9f,8f).y,p(12f,11f).x,p(12f,11f).y);cubicTo(p(15f,8f).x,p(15f,8f).y,p(19f,12f).x,p(19f,12f).y,p(12f,17f).x,p(12f,17f).y);close()};line(5f,8f,19f,8f,Color(0xFFFFD27A),1.5f) }
        "gift_money" -> { rect(3f,7f,18f,12f,Color(0xFFF8FAFC),1f,true);text("¥",12f,16f,7f);line(7f,7f,7f,19f,accent,2f);arc(180f,180f,5f,2f,5f,7f,accent);arc(180f,180f,10f,2f,5f,7f,accent) }
        "envelope" -> { rect(3f,6f,18f,13f,pale,2f,true);line(3f,7f,12f,14f,accent,1.5f);line(21f,7f,12f,14f,accent,1.5f);path(Color(0xFFE86B7B)){moveTo(p(12f,18f).x,p(12f,18f).y);cubicTo(p(6f,14f).x,p(6f,14f).y,p(9f,10f).x,p(9f,10f).y,p(12f,13f).x,p(12f,13f).y);cubicTo(p(15f,10f).x,p(15f,10f).y,p(18f,14f).x,p(18f,14f).y,p(12f,18f).x,p(12f,18f).y)} }
        "condolence" -> { path(accent.copy(alpha=.35f)){moveTo(p(12f,21f).x,p(12f,21f).y);cubicTo(p(1f,14f).x,p(1f,14f).y,p(5f,5f).x,p(5f,5f).y,p(12f,10f).x,p(12f,10f).y);cubicTo(p(19f,5f).x,p(19f,5f).y,p(23f,14f).x,p(23f,14f).y,p(12f,21f).x,p(12f,21f).y)};rect(10f,3f,4f,9f,Color(0xFFFFE7A6),1f,true);path(Color(0xFFF2A84A)){moveTo(p(12f,0f).x,p(12f,0f).y);lineTo(p(9f,5f).x,p(9f,5f).y);lineTo(p(15f,5f).x,p(15f,5f).y);close()} }
        "host_meal" -> { circle(12f,13f,7f,Color(0xFFF8FAFC),true);circle(12f,13f,4f,pale,true);line(4f,4f,18f,18f,accent,1.8f);line(7f,3f,21f,17f,ink,1.2f) }
        "family_meal" -> { circle(12f,15f,7f,pale,true);repeat(3){i->val x=6f+i*6f;circle(x,6f,2.2f,if(i==1)accent.copy(alpha=.45f) else Color(0xFFF8FAFC),true);line(x,8.5f,x,12f,ink,1.2f)};circle(12f,15f,3f,Color(0xFFF8FAFC),true) }
        "friend_meal" -> { repeat(2){i->circle(7f+i*10f,14f,5f,pale,true);circle(7f+i*10f,14f,2f,Color(0xFFF8FAFC),true)};line(9f,7f,15f,18f,accent,1.8f);line(15f,7f,9f,18f,ink,1.2f) }
        "team" -> { repeat(3){i->circle(5f+i*7f,7f+(i%2)*2f,2.5f,if(i==1)accent.copy(alpha=.45f) else pale,true)};arc(180f,180f,1f,12f,8f,9f,ink);arc(180f,180f,8f,11f,8f,10f,accent,1.8f);arc(180f,180f,15f,12f,8f,9f,ink) }
        "wedding" -> { circle(9f,13f,6f,Color.Transparent,true);circle(15f,13f,6f,Color.Transparent,true);circle(12f,4f,2f,accent.copy(alpha=.5f));line(12f,6f,12f,8f,accent) }
        "longevity" -> { rect(5f,11f,14f,9f,pale,2f,true);rect(7f,7f,10f,5f,accent.copy(alpha=.3f),2f,true);text("寿",12f,18f,6f);line(12f,7f,12f,3f);circle(12f,2f,1f,Color(0xFFF2A84A)) }
        "baby" -> { circle(12f,12f,8f,pale,true);arc(205f,130f,8f,4f,8f,6f,accent,1.8f);circle(9f,12f,1f,ink);circle(15f,12f,1f,ink);arc(0f,180f,9f,14f,6f,4f,accent);rect(17f,13f,4f,8f,Color(0xFFF8FAFC),1f,true);rect(18f,10f,2f,4f,accent.copy(alpha=.35f),.5f,true) }
        "graduation" -> { path(pale){moveTo(p(2f,9f).x,p(2f,9f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(22f,9f).x,p(22f,9f).y);lineTo(p(12f,15f).x,p(12f,15f).y);close()};line(6f,12f,6f,18f,accent,1.8f);circle(6f,20f,1.5f,accent);arc(0f,180f,7f,12f,10f,7f,ink) }
        "birthday_gift" -> { rect(4f,10f,16f,11f,pale,2f,true);rect(3f,7f,18f,5f,accent.copy(alpha=.3f),1f,true);line(12f,7f,12f,21f,accent);repeat(3){i->line(8f+i*4f,7f,8f+i*4f,3f,ink,.9f);circle(8f+i*4f,2f,.8f,Color(0xFFF2A84A))} }
        "wedding_gift" -> { rect(4f,10f,16f,11f,pale,2f,true);rect(3f,7f,18f,5f,accent.copy(alpha=.3f),1f,true);line(12f,7f,12f,21f,accent);circle(9f,5f,3f,Color.Transparent,true);circle(15f,5f,3f,Color.Transparent,true) }
        "souvenir" -> { rect(5f,7f,14f,13f,pale,2f,true);arc(180f,180f,8f,3f,8f,8f,accent);text("★",12f,16f,6f) }
        "flowers" -> { repeat(5){i->val a=Math.toRadians(i*72.0);circle(12f+(kotlin.math.cos(a)*4f).toFloat(),9f+(kotlin.math.sin(a)*4f).toFloat(),2.5f,if(i%2==0)accent.copy(alpha=.55f) else pale,true)};circle(12f,9f,2f,Color(0xFFF2C14E));line(12f,12f,12f,22f,Color(0xFF67A969),1.8f);line(12f,17f,7f,14f,Color(0xFF67A969));line(12f,18f,17f,15f,Color(0xFF67A969)) }
        else -> { rect(3f,4f,13f,10f,pale,3f,true);path(pale){moveTo(p(7f,14f).x,p(7f,14f).y);lineTo(p(5f,19f).x,p(5f,19f).y);lineTo(p(11f,14f).x,p(11f,14f).y);close()};rect(10f,11f,11f,8f,accent.copy(alpha=.2f),3f,true);repeat(3){i->circle(7f+i*4f,9f,1f,accent)} }
    }

    fun digital(kind: String) = when (kind) {
        "phone", "tablet" -> device(kind == "tablet")
        "laptop" -> { rect(5f,4f,14f,12f,pale,1f,true);line(2f,20f,22f,20f,ink,2f);line(6f,16f,4f,20f);line(18f,16f,20f,20f) }
        "camera" -> { rect(3f,7f,18f,12f,pale,2f,true);circle(12f,13f,4f,Color.Transparent,true);circle(12f,13f,2f,accent);rect(6f,5f,5f,4f,accent.copy(alpha=.3f),1f,true) }
        "camcorder" -> { rect(3f,7f,13f,11f,pale,2f,true);path(accent.copy(alpha=.35f)){moveTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(22f,7f).x,p(22f,7f).y);lineTo(p(22f,18f).x,p(22f,18f).y);lineTo(p(16f,15f).x,p(16f,15f).y);close()};circle(8f,12f,3f,Color.Transparent,true) }
        "headphones" -> { arc(180f,180f,4f,3f,16f,16f,ink,2f);rect(3f,11f,5f,9f,pale,2f,true);rect(16f,11f,5f,9f,pale,2f,true) }
        "charger" -> {
            rect(6f,6f,12f,13f,pale,2f,true)
            line(9f,6f,9f,2f,ink,1.8f); line(15f,6f,15f,2f,ink,1.8f)
            rect(9f,16f,6f,3f,Color(0xFFF8FAFC),.7f,true)
            line(12f,19f,12f,22f,accent,1.8f)
            path(accent){moveTo(p(13f,8f).x,p(13f,8f).y);lineTo(p(9f,13f).x,p(9f,13f).y);lineTo(p(13f,13f).x,p(13f,13f).y);lineTo(p(11f,17f).x,p(11f,17f).y);lineTo(p(17f,11f).x,p(17f,11f).y);lineTo(p(13f,11f).x,p(13f,11f).y);close()}
        }
        "carcharger" -> {
            path(pale){moveTo(p(7f,4f).x,p(7f,4f).y);lineTo(p(17f,4f).x,p(17f,4f).y);lineTo(p(16f,15f).x,p(16f,15f).y);lineTo(p(14f,19f).x,p(14f,19f).y);lineTo(p(10f,19f).x,p(10f,19f).y);lineTo(p(8f,15f).x,p(8f,15f).y);close()}
            rect(8f,3f,8f,4f,accent.copy(alpha=.35f),2f,true)
            line(6f,11f,9f,11f,accent,1.5f); line(15f,11f,18f,11f,accent,1.5f)
            circle(12f,21f,1.7f,Color(0xFFD8DDE5),true)
            path(accent){moveTo(p(13f,7f).x,p(13f,7f).y);lineTo(p(10f,12f).x,p(10f,12f).y);lineTo(p(13f,12f).x,p(13f,12f).y);lineTo(p(11f,16f).x,p(11f,16f).y);lineTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(13f,10f).x,p(13f,10f).y);close()}
        }
        "cable", "network" -> { arc(10f,250f,4f,5f,16f,13f,accent,2f);rect(2f,4f,6f,5f,pale,1f,true);rect(16f,15f,6f,5f,pale,1f,true);if(kind=="network") repeat(3){i->line(18f+i,15f,18f+i,12f,ink,.8f)}; Unit }
        "powerbank" -> { rect(6f,3f,12f,18f,pale,2f,true);rect(9f,6f,6f,2f,accent.copy(alpha=.5f),1f);path(accent){moveTo(p(13f,9f).x,p(13f,9f).y);lineTo(p(9f,14f).x,p(9f,14f).y);lineTo(p(12f,14f).x,p(12f,14f).y);lineTo(p(10.5f,19f).x,p(10.5f,19f).y);lineTo(p(16f,12f).x,p(16f,12f).y);lineTo(p(13f,12f).x,p(13f,12f).y);close()} }
        "wireless" -> { circle(12f,13f,8f,pale,true);circle(12f,13f,3f,Color.Transparent,true);path(accent){moveTo(p(13f,5f).x,p(13f,5f).y);lineTo(p(9f,12f).x,p(9f,12f).y);lineTo(p(13f,12f).x,p(13f,12f).y);lineTo(p(11f,18f).x,p(11f,18f).y);lineTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(13f,10f).x,p(13f,10f).y);close()} }
        "phone_case" -> { rect(7f,2f,10f,20f,accent.copy(alpha=.12f),3f,true);rect(8.5f,3.5f,7f,17f,Color.Transparent,2f,true);rect(9f,4f,4.5f,5f,pale,1.5f,true);circle(10.5f,5.7f,.8f,ink);circle(12.2f,7.2f,.8f,accent);line(17f,9f,19f,9f,accent,1.4f);line(17f,12f,19f,12f,accent,1.4f) }
        "tablet_case" -> { rect(2f,5f,20f,14f,accent.copy(alpha=.12f),2.2f,true);rect(4f,7f,13f,10f,Color.Transparent,1.5f,true);circle(6f,9f,.8f,ink);line(17f,6f,21f,11f,accent,1.5f);line(21f,11f,17f,18f,accent,1.5f);line(17f,18f,17f,6f,ink,1.1f) }
        "phone_film" -> { rect(7f,2f,10f,20f,Color(0xFFF8FAFC).copy(alpha=.26f),2f,true);line(9f,5f,15f,5f,accent,.9f);path(accent.copy(alpha=.32f)){moveTo(p(14f,2f).x,p(14f,2f).y);lineTo(p(18f,2f).x,p(18f,2f).y);lineTo(p(18f,6f).x,p(18f,6f).y);close()};line(19f,4f,22f,2f,accent,1.2f);line(20f,6f,23f,7f,accent,1.2f) }
        "computer_film" -> { rect(2f,4f,20f,13f,Color(0xFFF8FAFC).copy(alpha=.24f),1.4f,true);path(accent.copy(alpha=.3f)){moveTo(p(17f,4f).x,p(17f,4f).y);lineTo(p(22f,4f).x,p(22f,4f).y);lineTo(p(22f,9f).x,p(22f,9f).y);close()};line(12f,17f,12f,20f,ink,1.4f);line(6f,21f,18f,21f,accent,1.8f);line(4f,7f,14f,7f,accent,.8f) }
        "fan" -> { circle(12f,12f,9f,pale,true);repeat(4){i->scope.rotate(i*90f,p(12f,12f)){path(accent.copy(alpha=.35f)){moveTo(p(12f,11f).x,p(12f,11f).y);cubicTo(p(17f,5f).x,p(17f,5f).y,p(21f,9f).x,p(21f,9f).y,p(14f,13f).x,p(14f,13f).y);close()}}};circle(12f,12f,2f,ink) }
        "keyboard" -> { rect(2f,7f,20f,11f,pale,2f,true);repeat(3){r->repeat(6){c->rect(4f+c*2.8f,9f+r*2.5f,2f,1.5f,if((r+c)%2==0) accent.copy(alpha=.35f) else Color(0xFFF8FAFC),.3f)}} }
        "mouse" -> { rect(7f,3f,10f,18f,pale,5f,true);line(12f,3f,12f,10f);line(9f,10f,15f,10f,accent);circle(12f,7f,1f,accent) }
        "mousepad" -> { scope.rotate(-4f,p(12f,12f)){rect(1f,5f,22f,15f,accent.copy(alpha=.12f),2.5f,true);line(3f,18f,21f,18f,accent,1.6f);rect(13f,8f,6f,9f,pale,3f,true);line(16f,8f,16f,12f,ink,1f);circle(16f,10f,.7f,accent);arc(185f,120f,15f,4f,7f,7f,ink,1f)} }
        "monitor" -> { rect(3f,3f,18f,14f,pale,1f,true);line(12f,17f,12f,21f);line(7f,21f,17f,21f,accent,2f) }
        "phone_stand" -> { rect(8f,2f,8f,14f,pale,2f,true);circle(12f,13f,.7f,accent);line(12f,16f,12f,21f,accent,2f);line(7f,22f,17f,22f,ink,2f);line(9f,18f,5f,21f,accent,1.4f) }
        "tablet_stand" -> { rect(3f,5f,18f,11f,pale,1.8f,true);circle(5.5f,10.5f,.7f,accent);line(12f,16f,12f,21f,accent,2f);line(6f,22f,18f,22f,ink,2f);line(8f,17f,5f,21f,accent,1.4f) }
        "computer_stand" -> { rect(4f,3f,16f,10f,pale,1.2f,true);path(accent.copy(alpha=.2f)){moveTo(p(3f,14f).x,p(3f,14f).y);lineTo(p(21f,14f).x,p(21f,14f).y);lineTo(p(19f,18f).x,p(19f,18f).y);lineTo(p(5f,18f).x,p(5f,18f).y);close()};repeat(5){i->line(7f+i*2.5f,15f,8f+i*2.5f,15f,ink,.8f)};line(8f,18f,6f,22f,accent,2f);line(16f,18f,18f,22f,accent,2f);line(5f,22f,19f,22f,ink,1.7f) }
        "speaker" -> { rect(6f,3f,12f,18f,pale,2f,true);circle(12f,14f,4f,Color.Transparent,true);circle(12f,7f,1.5f,accent) }
        "microphone" -> { rect(9f,3f,6f,12f,pale,3f,true);arc(0f,180f,5f,8f,14f,11f,accent,1.8f);line(12f,19f,12f,22f);line(8f,22f,16f,22f) }
        "soundcard" -> { rect(3f,5f,18f,14f,pale,2f,true);repeat(3){i->circle(7f+i*5f,10f,1.4f,accent.copy(alpha=.5f));line(7f+i*5f,13f,7f+i*5f,17f)} }
        "drive" -> {
            rect(3f,4f,18f,16f,Color(0xFFE8ECF1),1.5f,true)
            circle(10f,12f,6f,Color(0xFFF8FAFC),true); circle(10f,12f,1.5f,accent)
            line(10f,12f,16f,8f,ink,1.5f); line(15f,8f,18f,8f,accent,1.8f)
            repeat(3){i->circle(18f,14f+i*2f,.55f,accent)}
        }
        "external_drive" -> {
            rect(5f,3f,14f,18f,pale,3f,true)
            line(8f,7f,16f,7f,accent,1.4f); circle(9f,16f,1f,Color(0xFF69B88B))
            rect(12f,15f,4f,2.5f,Color(0xFFF8FAFC),.5f,true)
            arc(200f,145f,14f,16f,8f,7f,ink,1.2f)
        }
        "usb", "usbcase" -> { scope.rotate(-8f,p(12f,12f)){rect(3f,8f,12f,9f,pale,2.2f,true);rect(15f,9f,7f,7f,Color(0xFFD8DDE5),.8f,true);rect(17f,10.5f,2f,1.5f,ink,.3f,true);rect(17f,13.5f,2f,1.5f,ink,.3f,true);circle(6f,12.5f,1.4f,Color.Transparent,true);line(14f,9f,14f,16f,accent,1.2f);if(kind=="usbcase") { arc(180f,180f,1f,5f,9f,10f,accent,1.4f);line(1f,10f,1f,18f,accent,1.4f) }} }
        "tf" -> { path {moveTo(p(6f,4f).x,p(6f,4f).y);lineTo(p(17f,4f).x,p(17f,4f).y);lineTo(p(20f,8f).x,p(20f,8f).y);lineTo(p(20f,21f).x,p(20f,21f).y);lineTo(p(6f,21f).x,p(6f,21f).y);close()};repeat(5){i->line(9f+i*2f,4f,9f+i*2f,8f,accent,.8f)} }
        "reader" -> { rect(4f,8f,16f,11f,pale,2f,true);rect(7f,4f,7f,7f,Color.Transparent,1f,true);line(8f,14f,16f,14f,accent,2f) }
        "ink", "toner" -> { if(kind=="ink"){path(pale){moveTo(p(4f,7f).x,p(4f,7f).y);lineTo(p(16f,7f).x,p(16f,7f).y);lineTo(p(20f,11f).x,p(20f,11f).y);lineTo(p(20f,20f).x,p(20f,20f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};rect(7f,4f,8f,5f,ink.copy(alpha=.75f),1f,true);rect(7f,11f,10f,6f,Color(0xFFF8FAFC),1f,true);repeat(4){i->circle(8.5f+i*2.7f,14f,1f,listOf(Color(0xFF111827),Color(0xFF49A6D8),Color(0xFFE05B86),Color(0xFFF1C64B))[i])};line(4f,20f,20f,20f,ink,1.2f)}else{rect(3f,8f,18f,9f,pale,2f,true);circle(7f,17f,2f,accent);circle(17f,17f,2f,accent);line(7f,8f,17f,8f,accent,2f)} }
        "a4_paper" -> {
            repeat(3){i->rect(4f+i*1.2f,5f-i*1.2f,15f,17f,Color(0xFFF8FAFC),.8f,true)}
            path(accent.copy(alpha=.24f)){moveTo(p(15.5f,2.6f).x,p(15.5f,2.6f).y);lineTo(p(20.2f,7.3f).x,p(20.2f,7.3f).y);lineTo(p(15.5f,7.3f).x,p(15.5f,7.3f).y);close()}
            text("A4",12f,16f,5.4f)
        }
        "photo_paper" -> {
            rect(3f,5f,18f,15f,Color(0xFFF8FAFC),1f,true)
            circle(17f,9f,2f,Color(0xFFF4C95D))
            path(Color(0xFF82B77A).copy(alpha=.55f)){moveTo(p(4f,19f).x,p(4f,19f).y);lineTo(p(9f,12f).x,p(9f,12f).y);lineTo(p(13f,16f).x,p(13f,16f).y);lineTo(p(16f,12f).x,p(16f,12f).y);lineTo(p(21f,19f).x,p(21f,19f).y);close()}
            line(5f,7f,15f,7f,Color(0xFFF8FAFC),1.1f)
        }
        "label_paper" -> {
            rect(4f,3f,16f,18f,Color(0xFFF8FAFC),1f,true)
            repeat(3){row->repeat(2){column->rect(6f+column*7f,5f+row*5f,5f,3.2f,if((row+column)%2==0)accent.copy(alpha=.34f) else Color(0xFFFFD88B).copy(alpha=.5f),1f,true)}}
            line(12f,4f,12f,20f,ink,.65f)
        }
        "printhead" -> { rect(4f,7f,16f,10f,pale,2f,true);repeat(5){i->circle(6f+i*3f,19f,.8f,if(i%2==0)accent else ink)};line(7f,11f,17f,11f,accent,2f) }
        "dock" -> { rect(3f,10f,18f,8f,pale,2f,true);repeat(4){i->rect(6f+i*3.5f,7f,2f,5f,Color.Transparent,.5f,true)};line(6f,15f,18f,15f,accent) }
        "phonefee" -> { device(false);text("¥",12f,15f,6f) }
        "signal" -> { repeat(4){i->rect(4f+i*4f,18f-i*4f,2.5f,3f+i*4f,if(i==3)accent else pale,.6f,true)} }
        "broadband" -> {
            rect(4f,5f,11f,14f,Color(0xFFF8FAFC),1.5f,true)
            rect(7f,9f,5f,4f,pale,.7f,true); circle(9.5f,16f,.8f,Color(0xFF69B88B))
            arc(20f,245f,12f,8f,9f,10f,accent,1.6f)
            circle(20f,18f,1f,accent); line(15f,19f,20f,19f,ink,1.3f)
        }
        "router" -> { rect(4f,11f,16f,8f,pale,2f,true);line(7f,11f,5f,5f);line(17f,11f,19f,5f);circle(9f,15f,1f,accent);circle(13f,15f,1f,accent);arc(210f,120f,7f,2f,10f,8f,accent,1.4f) }
        "watch", "band" -> { rect(8f,7f,8f,10f,pale,2f,true);rect(10f,1f,4f,6f,accent.copy(alpha=.25f),1f,true);rect(10f,17f,4f,6f,accent.copy(alpha=.25f),1f,true);if(kind=="watch"){line(12f,9f,12f,12f);line(12f,12f,14f,14f,accent)}else{circle(12f,12f,2f,accent)} }
        "watch_strap" -> {
            // A replacement strap is shown without a watch face: buckle above,
            // fastening holes below, and a visible gap between both halves.
            rect(8f,1f,8f,8f,accent.copy(alpha=.28f),2f,true)
            rect(9.5f,2f,5f,3.5f,Color.Transparent,1f,true)
            line(12f,5.5f,12f,8f,ink,1f)
            rect(8f,15f,8f,8f,accent.copy(alpha=.28f),2f,true)
            repeat(3) { i -> circle(12f,17f + i * 2.1f,0.65f,ink) }
            line(9f,11f,15f,11f,accent,1.4f); line(9f,13f,15f,13f,accent,1.4f)
        }
        "vr" -> { path {moveTo(p(3f,7f).x,p(3f,7f).y);lineTo(p(21f,7f).x,p(21f,7f).y);lineTo(p(19f,17f).x,p(19f,17f).y);cubicTo(p(15f,19f).x,p(15f,19f).y,p(14f,14f).x,p(14f,14f).y,p(12f,14f).x,p(12f,14f).y);cubicTo(p(10f,14f).x,p(10f,14f).y,p(9f,19f).x,p(9f,19f).y,p(5f,17f).x,p(5f,17f).y);close()};circle(8f,11f,2f,accent.copy(alpha=.35f));circle(16f,11f,2f,accent.copy(alpha=.35f)) }
        "gimbal" -> { rect(5f,4f,9f,7f,pale,1f,true);arc(270f,180f,10f,7f,8f,8f,accent,1.8f);line(18f,11f,15f,22f,ink,2.2f) }
        else -> { rect(4f,4f,16f,16f,pale,3f,true);circle(12f,12f,4f,Color.Transparent,true);line(7f,20f,17f,20f,accent,2f) }
    }

    fun health(kind: String) = when (kind) {
        "registration", "checkup" -> { rect(5f,5f,14f,16f,Color(0xFFF8FAFC),1f,true);rect(9f,3f,6f,5f,accent.copy(alpha=.35f),1f,true);if(kind=="registration") cross(12f,14f) else repeat(3){i->line(9f,11f+i*3f,17f,11f+i*3f,if(i==2)accent else ink)} }
        "doctor" -> { circle(12f,7f,4f,pale,true);arc(180f,180f,4f,12f,16f,10f,accent,1.8f);line(8f,13f,12f,17f);line(16f,13f,12f,17f);cross(12f,19f,2.8f) }
        "vaccine", "acupuncture" -> syringe(kind == "acupuncture")
        "tooth" -> { path(Color(0xFFF8FAFC)){moveTo(p(7f,4f).x,p(7f,4f).y);cubicTo(p(3f,8f).x,p(3f,8f).y,p(7f,21f).x,p(7f,21f).y,p(10f,15f).x,p(10f,15f).y);cubicTo(p(12f,12f).x,p(12f,12f).y,p(14f,21f).x,p(14f,21f).y,p(17f,15f).x,p(17f,15f).y);cubicTo(p(21f,5f).x,p(21f,5f).y,p(14f,3f).x,p(14f,3f).y,p(12f,5f).x,p(12f,5f).y);cubicTo(p(10f,3f).x,p(10f,3f).y,p(8f,3f).x,p(8f,3f).y,p(7f,4f).x,p(7f,4f).y);close()} }
        "cold" -> { pill();repeat(3){i->line(4f+i*3f,4f,5f+i*3f,2f,Color(0xFF65A9D8),1f)} }
        "stomach" -> { path {moveTo(p(10f,3f).x,p(10f,3f).y);lineTo(p(10f,10f).x,p(10f,10f).y);cubicTo(p(10f,16f).x,p(10f,16f).y,p(18f,12f).x,p(18f,12f).y,p(19f,18f).x,p(19f,18f).y);cubicTo(p(20f,22f).x,p(20f,22f).y,p(10f,22f).x,p(10f,22f).y,p(7f,18f).x,p(7f,18f).y);cubicTo(p(4f,14f).x,p(4f,14f).y,p(7f,8f).x,p(7f,8f).y,p(7f,3f).x,p(7f,3f).y);close()} }
        "fever" -> { rect(10f,3f,4f,14f,Color.Transparent,2f,true);circle(12f,18f,4f,pale,true);line(12f,7f,12f,17f,Color(0xFFE65B5B),2f);repeat(3){i->line(15f,7f+i*3f,18f,7f+i*3f)} }
        "cough" -> lungs()
        "eye" -> { arc(205f,130f,3f,6f,18f,12f,ink,1.8f);arc(25f,130f,3f,6f,18f,12f,ink,1.8f);circle(12f,12f,3f,accent.copy(alpha=.45f));path(Color(0xFF69AFD0)){moveTo(p(18f,4f).x,p(18f,4f).y);cubicTo(p(13f,10f).x,p(13f,10f).y,p(22f,11f).x,p(22f,11f).y,p(18f,4f).x,p(18f,4f).y)} }
        "bandage" -> { scope.rotate(-35f,p(12f,12f)){rect(3f,8f,18f,8f,pale,4f,true);rect(9f,8f,6f,8f,accent.copy(alpha=.35f),1f,true);repeat(2){i->circle(6f+i*12f,12f,.8f,ink)}} }
        "iodine" -> medicineBottle("I")
        "roll" -> { circle(10f,12f,7f,pale,true);circle(10f,12f,3f,Color(0xFFF8FAFC),true);rect(10f,9f,11f,7f,accent.copy(alpha=.25f),1f,true) }
        "mask" -> { path {moveTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(20f,8f).x,p(20f,8f).y);lineTo(p(18f,18f).x,p(18f,18f).y);lineTo(p(6f,18f).x,p(6f,18f).y);close()};arc(90f,180f,1f,7f,6f,12f);arc(270f,180f,17f,7f,6f,12f);repeat(2){i->line(8f,11f+i*3f,16f,11f+i*3f,accent)} }
        "swab" -> { repeat(2){i->scope.rotate(if(i==0)-35f else 35f,p(12f,12f)){line(5f,12f,19f,12f,ink,1.3f);circle(4f,12f,2f,Color(0xFFF8FAFC),true);circle(20f,12f,2f,Color(0xFFF8FAFC),true)}} }
        "supplement" -> medicineBottle("+")
        "bone" -> { rect(4f,5f,16f,15f,Color(0xFFF8FAFC),2f,true);repeat(2){r->repeat(3){c->circle(8f+c*4f,10f+r*5f,1.7f,if((r+c)%2==0)accent.copy(alpha=.55f) else pale,true)}};rect(8f,2f,8f,5f,accent.copy(alpha=.32f),1f,true);text("Ca",12f,23f,3.8f) }
        "vitamin" -> { pill();text("V",12f,14.5f,5f) }
        "fishoil" -> { path {moveTo(p(4f,12f).x,p(4f,12f).y);cubicTo(p(8f,5f).x,p(8f,5f).y,p(18f,6f).x,p(18f,6f).y,p(20f,12f).x,p(20f,12f).y);cubicTo(p(17f,18f).x,p(17f,18f).y,p(8f,19f).x,p(8f,19f).y,p(4f,12f).x,p(4f,12f).y);close()};path(accent.copy(alpha=.45f)){moveTo(p(4f,12f).x,p(4f,12f).y);lineTo(p(1f,7f).x,p(1f,7f).y);lineTo(p(1f,17f).x,p(1f,17f).y);close()};circle(16f,11f,.8f,ink) }
        "protein" -> { rect(5f,6f,14f,15f,pale,2f,true);rect(4f,4f,16f,5f,accent.copy(alpha=.35f),1f,true);text("PRO",12f,16f,4f) }
        "tuina", "massage" -> hands(kind == "massage")
        "cupping" -> { repeat(3){i->arc(0f,180f,3f+i*7f,7f,6f,12f,accent,1.7f);line(3f+i*7f,13f,9f+i*7f,13f)} }
        "therapy" -> { circle(12f,12f,9f,pale,true);line(4f,12f,8f,12f);line(8f,12f,10f,7f,accent,1.8f);line(10f,7f,13f,17f,accent,1.8f);line(13f,17f,16f,11f,accent,1.8f);line(16f,11f,20f,11f) }
        "gym", "dumbbell" -> dumbbell()
        "trainer" -> { circle(12f,5f,3f,pale,true);line(12f,8f,12f,16f,accent,2f);line(12f,10f,5f,13f);line(12f,10f,19f,13f);line(12f,16f,7f,22f);line(12f,16f,17f,22f) }
        "yoga" -> { rect(3f,16f,18f,5f,pale,2f,true);circle(12f,6f,2.5f,accent.copy(alpha=.4f));arc(200f,140f,5f,7f,14f,10f,ink,1.6f);line(8f,14f,4f,18f);line(16f,14f,20f,18f) }
        else -> firstAidKit()
    }

    fun fashion(kind: String) = when (kind) {
        "coat", "trench" -> {
            longTop(kind == "trench")
            // A real outer coat has lapels, a centre opening and buttons.
            line(9f,5f,12f,10f,accent,1.2f); line(15f,5f,12f,10f,accent,1.2f)
            line(12f,10f,12f,21f,ink,.9f)
            circle(14f,13f,.7f,accent); circle(14f,17f,.7f,accent)
        }
        "sweater", "hoodie" -> {
            longTop(kind == "hoodie", knit = kind == "sweater")
            if (kind == "sweater") {
                arc(0f,180f,9f,3f,6f,5f,accent,1.2f)
                line(8f,19.5f,16f,19.5f,accent,1.1f)
            }
            Unit
        }
        "tshirt", "shirt" -> shortTop(kind == "shirt")
        "blouse" -> {
            longTop(false)
            arc(180f,180f,8f,4f,8f,6f,accent,1.4f)
            repeat(3){i->circle(12f,11f+i*3f,.65f,accent)}
            line(7f,18f,17f,18f,accent,1f)
        }
        "nightdress" -> {
            path(Color(0xFFF2D5E5).copy(alpha=.58f)) {
                moveTo(p(9f,3f).x,p(9f,3f).y); lineTo(p(15f,3f).x,p(15f,3f).y)
                lineTo(p(16f,8f).x,p(16f,8f).y); lineTo(p(21f,21f).x,p(21f,21f).y)
                lineTo(p(3f,21f).x,p(3f,21f).y); lineTo(p(8f,8f).x,p(8f,8f).y); close()
            }
            arc(0f,180f,9f,2f,6f,5f,accent,1.2f)
            line(6f,17f,18f,17f,accent,1.1f)
        }
        "vest" -> {
            path {
                moveTo(p(8f,3f).x,p(8f,3f).y); lineTo(p(16f,3f).x,p(16f,3f).y)
                lineTo(p(18f,7f).x,p(18f,7f).y); lineTo(p(16f,21f).x,p(16f,21f).y)
                lineTo(p(8f,21f).x,p(8f,21f).y); lineTo(p(6f,7f).x,p(6f,7f).y); close()
            }
            arc(180f,180f,5.5f,4f,5f,8f,accent,1.4f); arc(180f,180f,13.5f,4f,5f,8f,accent,1.4f)
            line(12f,7f,12f,20f,ink,.9f)
        }
        "pajamas" -> {
            // Buttoned long-sleeve top plus a separate pair of trousers.
            path {
                moveTo(p(5f,3f).x,p(5f,3f).y); lineTo(p(1f,7f).x,p(1f,7f).y)
                lineTo(p(3f,11f).x,p(3f,11f).y); lineTo(p(5f,9f).x,p(5f,9f).y)
                lineTo(p(5f,15f).x,p(5f,15f).y); lineTo(p(12f,15f).x,p(12f,15f).y)
                lineTo(p(12f,9f).x,p(12f,9f).y); lineTo(p(14f,11f).x,p(14f,11f).y)
                lineTo(p(16f,7f).x,p(16f,7f).y); lineTo(p(12f,3f).x,p(12f,3f).y); close()
            }
            line(8.5f,7f,8.5f,14f,accent,1f); circle(10f,9f,.55f,accent); circle(10f,12f,.55f,accent)
            path(accent.copy(alpha=.18f)) {
                moveTo(p(15f,10f).x,p(15f,10f).y); lineTo(p(22f,10f).x,p(22f,10f).y)
                lineTo(p(21f,22f).x,p(21f,22f).y); lineTo(p(18.5f,22f).x,p(18.5f,22f).y)
                lineTo(p(18f,15f).x,p(18f,15f).y); lineTo(p(17.5f,22f).x,p(17.5f,22f).y)
                lineTo(p(15f,22f).x,p(15f,22f).y); close()
            }
        }
        "down_coat" -> {
            longTop(false)
            repeat(4){i->line(8f,9f+i*3f,16f,9f+i*3f,accent,1f)}
            line(12f,7f,12f,22f,ink,1f)
            arc(180f,180f,8f,1f,8f,7f,accent,1.5f)
        }
        "shoes" -> shoe("sneaker")
        "haircut" -> { circle(12f,10f,6f,pale,true);arc(190f,160f,6f,4f,12f,8f,accent,2f);line(5f,21f,19f,7f,ink,1.8f);circle(5f,21f,2.2f,Color.Transparent,true);circle(8f,20f,2.2f,Color.Transparent,true) }
        "hairdye" -> { circle(10f,10f,6f,pale,true);arc(190f,160f,4f,3f,12f,10f,accent,2.4f);line(15f,20f,20f,5f,ink,2f);rect(17f,3f,5f,5f,accent.copy(alpha=.35f),1f,true);repeat(3){i->line(18f+i*1.5f,3f,18f+i*1.5f,1f,accent,.8f)} }
        "manicure" -> { path {moveTo(p(7f,21f).x,p(7f,21f).y);lineTo(p(5f,10f).x,p(5f,10f).y);cubicTo(p(5f,7f).x,p(5f,7f).y,p(8f,8f).x,p(8f,8f).y,p(8f,10f).x,p(8f,10f).y);lineTo(p(8f,4f).x,p(8f,4f).y);lineTo(p(11f,4f).x,p(11f,4f).y);lineTo(p(11f,9f).x,p(11f,9f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(15f,3f).x,p(15f,3f).y);lineTo(p(15f,10f).x,p(15f,10f).y);lineTo(p(17f,6f).x,p(17f,6f).y);lineTo(p(20f,7f).x,p(20f,7f).y);lineTo(p(18f,18f).x,p(18f,18f).y);close()};repeat(3){i->rect(8f+i*3.5f,3f,2f,3f,Color(0xFFE06B9A),1f)} }
        "nail_polish" -> {
            // Coloured glass bottle, long cap and the brush visible inside.
            rect(7f,9f,10f,12f,Color(0xFFE88AA9).copy(alpha=.68f),2.5f,true)
            rect(9f,2f,6f,8f,ink.copy(alpha=.78f),1.5f,true)
            line(12f,9f,12f,15f,Color(0xFFF8FAFC),.9f)
            circle(12f,17f,2.5f,Color(0xFFD94B7D),true)
            line(8.5f,20f,15.5f,20f,accent,1f)
        }
        "beauty" -> { circle(12f,11f,8f,pale,true);arc(200f,140f,7f,4f,10f,8f,accent,2f);circle(9f,11f,1f,ink);circle(15f,11f,1f,ink);arc(20f,140f,9f,13f,6f,4f,accent);repeat(3){i->circle(19f+i*.8f,5f-i*1.2f,.8f,accent)} }
        "cleanser" -> { scope.rotate(-12f,p(12f,12f)){path {moveTo(p(8f,3f).x,p(8f,3f).y);lineTo(p(16f,3f).x,p(16f,3f).y);lineTo(p(18f,21f).x,p(18f,21f).y);lineTo(p(6f,21f).x,p(6f,21f).y);close()};line(8f,8f,16f,8f,accent);circle(12f,14f,2f,accent.copy(alpha=.35f))} }
        "lotion" -> { rect(7f,6f,10f,15f,pale,2.5f,true);rect(9f,3f,6f,4f,accent.copy(alpha=.35f),1f,true);line(12f,10f,12f,17f,accent,1.4f);circle(12f,18f,1.2f,accent.copy(alpha=.5f)) }
        "cream", "eyecream" -> { circle(12f,14f,7f,pale,true);rect(5f,7f,14f,5f,accent.copy(alpha=.3f),2f,true);if(kind=="eyecream"){arc(205f,130f,7f,12f,10f,6f,ink,1.4f);circle(12f,15f,1.2f,accent)}else circle(12f,15f,2f,accent.copy(alpha=.4f)) }
        "serum" -> { rect(7f,8f,10f,13f,pale,2f,true);line(12f,8f,12f,3f,accent,1.7f);circle(12f,2f,2f,accent.copy(alpha=.35f));path(accent){moveTo(p(12f,11f).x,p(12f,11f).y);cubicTo(p(7f,17f).x,p(7f,17f).y,p(17f,18f).x,p(17f,18f).y,p(12f,11f).x,p(12f,11f).y)} }
        "shaving_foam" -> {
            // Pressurised shaving-foam can with a soft foam cap, kept distinct
            // from the pump bottles used by ordinary skincare products.
            rect(7f,7f,10f,14f,Color(0xFFE7EEF3),2.5f,true)
            rect(9f,3f,6f,5f,accent.copy(alpha=.36f),1.2f,true)
            line(12f,3f,12f,1.8f,ink,1.1f); line(12f,1.8f,16f,1.8f,ink,1.1f)
            circle(9f,7f,2.1f,Color(0xFFFFFBF2)); circle(12f,6f,2.8f,Color(0xFFFFFBF2)); circle(15f,7f,2.1f,Color(0xFFFFFBF2))
            arc(205f,130f,8f,12f,8f,6f,accent,1.35f)
            line(9f,18f,15f,18f,accent,1f)
        }
        "foundation" -> { rect(7f,7f,10f,14f,pale,2f,true);rect(9f,2f,6f,6f,accent.copy(alpha=.35f),1f,true);circle(12f,14f,3f,Color(0xFFD6A07D));line(9f,19f,15f,19f,accent) }
        "eyeshadow" -> { rect(3f,7f,18f,11f,pale,2f,true);repeat(4){i->circle(6f+i*4f,12.5f,2f,listOf(Color(0xFFD88BB2),Color(0xFFB48ACB),Color(0xFFD8AA71),Color(0xFF8D7088))[i])};line(4f,6f,20f,3f,ink,1.3f) }
        "costume" -> { shortTop(false);text("★",12f,16f,6f) }
        "sneaker", "leather_shoe", "sandal", "slipper" -> shoe(kind)
        else -> shortTop(false)
    }

    fun groceries(kind: String) = when (kind) {
        "cheese" -> {
            path(Color(0xFFF3C64F).copy(alpha=.8f)) {
                moveTo(p(4f,19f).x,p(4f,19f).y); lineTo(p(8f,7f).x,p(8f,7f).y)
                lineTo(p(20f,4f).x,p(20f,4f).y); lineTo(p(20f,19f).x,p(20f,19f).y); close()
            }
            circle(13f,12f,1.5f,Color(0xFFDBA938)); circle(17f,16f,1.1f,Color(0xFFDBA938)); circle(16f,8f,.9f,Color(0xFFDBA938))
        }
        "rice_bag" -> {
            path(Color(0xFFF8F0D9)) {
                moveTo(p(7f,3f).x,p(7f,3f).y); lineTo(p(17f,3f).x,p(17f,3f).y)
                lineTo(p(19f,20f).x,p(19f,20f).y); lineTo(p(5f,20f).x,p(5f,20f).y); close()
            }
            line(7f,6f,17f,6f,accent,1.6f); text("米",12f,16f,6.5f)
            repeat(3){i->circle(9f+i*3f,9f,.7f,Color(0xFFE7D7A9))}
        }
        "noodle_bundle" -> {
            repeat(9){i->line(5f+i*1.7f,3f+(i%2),5f+i*1.7f,21f-(i%3),Color(0xFFE9C06B),1.2f)}
            rect(4f,10f,16f,5f,accent.copy(alpha=.35f),1f,true)
        }
        "oats" -> {
            rect(5f,5f,14f,16f,Color(0xFFF3E1B6),2f,true)
            repeat(5){i->val x=8f+(i%3)*4f; val y=11f+(i/3)*5f; arc(190f,150f,x-2f,y-3f,4f,6f,Color(0xFFBA8D48),1.2f)}
            line(6f,8f,18f,8f,accent,1.5f)
        }
        "sesame" -> {
            repeat(12){i->scope.rotate((i*29).toFloat(),p(12f,12f)){arc(180f,180f,10.8f,4f+(i%4)*4.2f,2.4f,5f,if(i%2==0)Color(0xFFEEE3C4) else Color(0xFF3F3730),1.1f)}}
        }
        "white_vinegar" -> {
            rect(7f,5f,10f,16f,Color(0xFFF5FAFC),2f,true); rect(9f,2f,6f,4f,accent.copy(alpha=.35f),1f,true)
            circle(12f,14f,3.5f,Color(0xFFD9EEF2).copy(alpha=.45f),true); text("醋",12f,16f,4.5f)
        }
        "tissue_box" -> {
            rect(3f,9f,18f,11f,Color(0xFFFFD6A6).copy(alpha=.48f),2f,true)
            path(Color(0xFFF8FAFC)) { moveTo(p(8f,10f).x,p(8f,10f).y); cubicTo(p(7f,4f).x,p(7f,4f).y,p(17f,3f).x,p(17f,3f).y,p(16f,10f).x,p(16f,10f).y); close() }
            line(6f,15f,18f,15f,accent,1f)
        }
        "flour" -> {
            rect(5f,4f,14f,17f,Color(0xFFF7F3E7),2f,true); line(5f,8f,19f,8f,accent,1.4f)
            text("低筋",12f,15.5f,4.2f); repeat(3){i->circle(9f+i*3f,18f,.55f,Color(0xFFD7C8A7))}
        }
        "pot_lid" -> {
            arc(180f,180f,3f,7f,18f,13f,accent,1.8f); line(3f,14f,21f,14f,ink,1.8f)
            arc(180f,180f,9f,3f,6f,6f,ink,1.4f); circle(12f,4f,.8f,accent)
        }
        "food_tongs" -> {
            line(7f,3f,11f,20f,ink,1.8f); line(17f,3f,13f,20f,ink,1.8f)
            arc(190f,140f,3f,1f,7f,6f,accent,1.5f); arc(210f,140f,14f,1f,7f,6f,accent,1.5f)
            line(11f,20f,13f,20f,accent,2f)
        }
        "storage_rack" -> {
            line(4f,3f,4f,22f,ink,1.8f); line(20f,3f,20f,22f,ink,1.8f)
            repeat(3){i->line(4f,6f+i*7f,20f,6f+i*7f,accent,1.6f)}
            rect(7f,8f,5f,4f,pale,1f,true); rect(13f,15f,5f,4f,pale,1f,true)
        }
        "beer" -> {
            // Transparent mug with amber beer and a generous white foam head.
            val glass = Path().apply {
                moveTo(p(4f, 6f).x, p(4f, 6f).y); lineTo(p(16f, 6f).x, p(16f, 6f).y)
                lineTo(p(15f, 21f).x, p(15f, 21f).y); lineTo(p(5f, 21f).x, p(5f, 21f).y); close()
            }
            scope.drawPath(glass, Color(0xFFFFC34A).copy(alpha = .74f))
            scope.drawPath(glass, ink, style = Stroke(1.25f * u, cap = StrokeCap.Round))
            // The handle sits outside the mug so the silhouette cannot be confused with a can or bottle.
            arc(270f, 180f, 14f, 9f, 8f, 9f, ink, 1.65f)
            arc(270f, 180f, 16f, 11f, 4f, 5f, Color(0xFFD89022), 1f)
            val foam = Color(0xFFFFFAEA)
            circle(6f, 6f, 2.5f, foam); circle(10f, 5f, 3f, foam); circle(14f, 6f, 2.6f, foam)
            line(4f, 7.5f, 16f, 7.5f, Color(0xFFE7AD38), .8f)
            repeat(3) { index -> line(7f + index * 3f, 10f, 7f + index * 3f, 18f, Color(0xFFFFDD79).copy(alpha = .78f), .85f) }
            circle(8f, 13f, .65f, Color(0xFFFFE7A0)); circle(12f, 16f, .5f, Color(0xFFFFE7A0))
        }
        "bottled_drink" -> {
            // Finished bottled tea: clear bottle, tea-coloured liquid, cap and a leaf mark without text.
            rect(9f, 2f, 6f, 4f, Color(0xFF6FAE8B), 1f, true)
            rect(8f, 5f, 8f, 3f, Color(0xFFE8F3EE), 1.2f, true)
            val bottle = Path().apply {
                moveTo(p(8f, 7f).x, p(8f, 7f).y); lineTo(p(16f, 7f).x, p(16f, 7f).y)
                cubicTo(p(18f, 9f).x, p(18f, 9f).y, p(18f, 11f).x, p(18f, 11f).y, p(18f, 13f).x, p(18f, 13f).y)
                lineTo(p(18f, 20f).x, p(18f, 20f).y); cubicTo(p(16f, 22f).x, p(16f, 22f).y, p(8f, 22f).x, p(8f, 22f).y, p(6f, 20f).x, p(6f, 20f).y)
                lineTo(p(6f, 13f).x, p(6f, 13f).y); cubicTo(p(6f, 11f).x, p(6f, 11f).y, p(6f, 9f).x, p(6f, 9f).y, p(8f, 7f).x, p(8f, 7f).y)
                close()
            }
            scope.drawPath(bottle, Color(0xFFEAF4F1).copy(alpha = .64f))
            scope.drawPath(bottle, ink, style = Stroke(1.2f * u, cap = StrokeCap.Round))
            val tea = Path().apply {
                moveTo(p(7f, 13f).x, p(7f, 13f).y); lineTo(p(17f, 13f).x, p(17f, 13f).y)
                lineTo(p(17f, 20f).x, p(17f, 20f).y); cubicTo(p(15f, 21f).x, p(15f, 21f).y, p(9f, 21f).x, p(9f, 21f).y, p(7f, 20f).x, p(7f, 20f).y); close()
            }
            scope.drawPath(tea, Color(0xFFC8873D).copy(alpha = .72f))
            val leaf = Path().apply {
                moveTo(p(9f, 16f).x, p(9f, 16f).y)
                cubicTo(p(10f, 12f).x, p(10f, 12f).y, p(15f, 12f).x, p(15f, 12f).y, p(15f, 14f).x, p(15f, 14f).y)
                cubicTo(p(14f, 17f).x, p(14f, 17f).y, p(11f, 18f).x, p(11f, 18f).y, p(9f, 16f).x, p(9f, 16f).y); close()
            }
            scope.drawPath(leaf, Color(0xFF5A9D62)); line(9f, 17f, 15f, 13f, Color(0xFF397846), .8f)
            line(8f, 10f, 16f, 10f, Color(0xFFFFFFFF).copy(alpha = .72f), .75f)
        }
        "other_use" -> {
            // A clean yellow star replaces the old English "other" badge.
            val star = Path().apply {
                repeat(10) { index ->
                    val angle = -Math.PI / 2 + index * Math.PI / 5
                    val radius = if (index % 2 == 0) 9f else 4.1f
                    val x = 12f + (kotlin.math.cos(angle) * radius).toFloat()
                    val y = 12f + (kotlin.math.sin(angle) * radius).toFloat()
                    if (index == 0) moveTo(p(x, y).x, p(x, y).y) else lineTo(p(x, y).x, p(x, y).y)
                }
                close()
            }
            scope.drawPath(star, Color(0xFFFFC83D))
            scope.drawPath(star, Color(0xFFD49516), style = Stroke(1.15f * u, cap = StrokeCap.Round))
            circle(9.5f, 9f, 1.1f, Color(0xFFFFE996).copy(alpha = .85f))
        }
        else -> squareSymbol("食")
    }

    fun home(kind: String) = when (kind) {
        "sticker" -> {
            rect(4f, 3f, 16f, 17f, pale, 3f, true)
            circle(9f, 9f, .8f, ink); circle(15f, 9f, .8f, ink)
            arc(15f, 150f, 8f, 10f, 8f, 5f, accent, 1.3f)
            path(accent.copy(alpha = .4f)) {
                moveTo(p(14f, 20f).x, p(14f, 20f).y)
                lineTo(p(20f, 14f).x, p(20f, 14f).y)
                lineTo(p(14f, 14f).x, p(14f, 14f).y); close()
            }
            line(14f, 20f, 14f, 14f); line(14f, 14f, 20f, 14f)
        }
        "hair_mask" -> { rect(5f,9f,14f,11f,pale,3f,true);rect(4f,6f,16f,5f,accent.copy(alpha=.3f),2f,true);repeat(3){i->arc(180f,180f,7f+i*3f,2f,4f,7f,ink,1f)} }
        "softener" -> { bottleShape();repeat(5){i->val a=Math.toRadians(i*72.0);circle(12f+(kotlin.math.cos(a)*3f).toFloat(),14f+(kotlin.math.sin(a)*3f).toFloat(),1.5f,accent.copy(alpha=.4f))};circle(12f,14f,1.4f,Color(0xFFF8FAFC)) }
        "laundry_pods" -> { repeat(4){i->circle(8f+(i%2)*8f,8f+(i/2)*8f,4.2f,if(i%2==0)accent.copy(alpha=.35f) else Color(0xFF75BFD0).copy(alpha=.35f),true);arc(210f,120f,5f+(i%2)*8f,5f+(i/2)*8f,6f,6f,Color(0xFFF8FAFC),1f)} }
        "utility_knife" -> { scope.rotate(-35f,p(12f,12f)){rect(3f,9f,13f,6f,pale,1f,true);path(Color(0xFFE9EDF0)){moveTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(22f,12f).x,p(22f,12f).y);lineTo(p(16f,14f).x,p(16f,14f).y);close()};line(7f,10f,7f,14f,accent,2f);line(17f,11f,19f,12f,ink,.8f)} }
        "tape" -> { circle(11f,12f,8f,pale,true);circle(11f,12f,3.5f,Color(0xFFF8FAFC),true);path(accent.copy(alpha=.35f)){moveTo(p(15f,6f).x,p(15f,6f).y);lineTo(p(22f,4f).x,p(22f,4f).y);lineTo(p(19f,16f).x,p(19f,16f).y);close()} }
        "gloves" -> { repeat(2){i->scope.rotate(if(i==0)-18f else 18f,p(9f+i*6f,12f)){rect(5f+i*6f,8f,7f,12f,pale,3f,true);repeat(4){f->line(6f+i*6f+f*1.7f,9f,6f+i*6f+f*1.7f,4f+f%2,ink,.8f)}}} }
        "condom" -> { rect(4f,3f,16f,18f,Color.Transparent,2f,true);circle(12f,12f,6f,pale,true);circle(12f,12f,3f,Color(0xFFF8FAFC),true);line(8f,5f,16f,5f,accent) }
        "mouthwash" -> { rect(8f,5f,8f,16f,Color(0xFFEAF8F7),2f,true);rect(9f,2f,6f,4f,accent.copy(alpha=.45f),1f,true);circle(12f,14f,3f,Color(0xFF73C8CB).copy(alpha=.35f),true);arc(200f,110f,9f,11f,6f,5f,Color(0xFFF8FAFC),1f) }
        "handsoap" -> { bottleShape();line(12f,3f,12f,1f);line(12f,1f,18f,1f);circle(12f,14f,2.5f,accent.copy(alpha=.35f));circle(15f,11f,1f,Color(0xFFF8FAFC)) }
        "facewash" -> { path {moveTo(p(8f,3f).x,p(8f,3f).y);lineTo(p(16f,3f).x,p(16f,3f).y);lineTo(p(19f,20f).x,p(19f,20f).y);lineTo(p(5f,20f).x,p(5f,20f).y);close()};line(7f,16f,17f,16f,accent,2f);circle(12f,11f,2f,accent.copy(alpha=.35f)) }
        "makeup_remover" -> { rect(7f,4f,10f,17f,Color(0xFFE9F3FA),2f,true);rect(9f,2f,6f,3f,accent.copy(alpha=.35f),1f,true);circle(12f,13f,4f,Color.Transparent,true);arc(210f,220f,9f,10f,6f,6f,accent,1.5f) }
        "laundry_liquid" -> { rect(5f,7f,14f,14f,pale,3f,true);rect(8f,3f,8f,5f,accent.copy(alpha=.35f),1f,true);circle(12f,14f,4f,Color(0xFF72B7D2).copy(alpha=.3f),true);path(accent){moveTo(p(12f,10f).x,p(12f,10f).y);cubicTo(p(8f,15f).x,p(8f,15f).y,p(16f,18f).x,p(16f,18f).y,p(12f,10f).x,p(12f,10f).y)} }
        "disinfectant" -> { bottleShape();cross(12f,14f,3f) }
        "collar_cleaner" -> { rect(7f,7f,10f,14f,pale,2f,true);rect(9f,3f,6f,5f,accent.copy(alpha=.35f),1f,true);path(Color(0xFFF8FAFC)){moveTo(p(8f,11f).x,p(8f,11f).y);lineTo(p(12f,15f).x,p(12f,15f).y);lineTo(p(16f,11f).x,p(16f,11f).y);lineTo(p(16f,18f).x,p(16f,18f).y);lineTo(p(8f,18f).x,p(8f,18f).y);close()} }
        "roll_paper" -> { circle(10f,12f,7f,Color(0xFFF8FAFC),true);circle(10f,12f,2.5f,pale,true);rect(10f,8f,11f,11f,Color(0xFFF8FAFC),1f,true);repeat(3){i->line(14f+i*3f,9f,14f+i*3f,18f,accent,.7f)} }
        "tissue" -> { rect(3f,9f,18f,11f,pale,2f,true);path(Color(0xFFF8FAFC)){moveTo(p(8f,10f).x,p(8f,10f).y);cubicTo(p(7f,4f).x,p(7f,4f).y,p(17f,3f).x,p(17f,3f).y,p(16f,10f).x,p(16f,10f).y);close()};text("抽纸",12f,17.2f,4.6f) }
        "kitchen_paper" -> { circle(8f,12f,5f,Color(0xFFF8FAFC),true);circle(8f,12f,1.8f,pale,true);rect(8f,7f,13f,12f,Color(0xFFF8FAFC),1f,true);repeat(2){i->line(13f+i*4f,8f,13f+i*4f,18f,accent,.8f)};line(10f,12f,19f,12f,accent,.8f) }
        "wet_wipe" -> { rect(3f,6f,18f,14f,Color(0xFFEAF6F6),3f,true);rect(8f,4f,8f,6f,Color(0xFFF8FAFC),2f,true);line(9f,7f,15f,7f,accent,1.5f);text("湿巾",12f,17.2f,4.6f) }
        "mop" -> { line(15f,2f,9f,17f,ink,2f);path(accent.copy(alpha=.3f)){moveTo(p(5f,15f).x,p(5f,15f).y);lineTo(p(13f,18f).x,p(13f,18f).y);lineTo(p(10f,23f).x,p(10f,23f).y);lineTo(p(3f,20f).x,p(3f,20f).y);close()};repeat(4){i->line(5f+i*2f,18f,4f+i*2f,22f,accent,.9f)} }
        "broom" -> { line(16f,2f,10f,16f,ink,2f);path(Color(0xFFE4B75C)){moveTo(p(7f,14f).x,p(7f,14f).y);lineTo(p(14f,17f).x,p(14f,17f).y);lineTo(p(12f,23f).x,p(12f,23f).y);lineTo(p(3f,20f).x,p(3f,20f).y);close()};repeat(3){i->line(6f+i*2f,17f,5f+i*2f,21f,ink,.7f)} }
        "dustpan" -> { path {moveTo(p(5f,13f).x,p(5f,13f).y);lineTo(p(18f,13f).x,p(18f,13f).y);lineTo(p(21f,22f).x,p(21f,22f).y);lineTo(p(3f,22f).x,p(3f,22f).y);close()};line(18f,13f,16f,2f,accent,2f);line(15f,2f,19f,2f,accent,2f) }
        "cloth" -> {
            path(Color(0xFFA5CBC8)) {
                start(5.2f, 5.1f); edge(20.9f, 7.6f); edge(18.4f, 16.7f)
                edge(13.3f, 20.7f); edge(3.5f, 18.5f); close()
            }
            path(Color(0xFFD0E1D9)) {
                start(13.3f, 20.7f); edge(13.9f, 15.6f); edge(18.4f, 16.7f); close()
            }
            line(7.1f, 8.7f, 16.7f, 10.5f, Color(0xFF628C8A), 1.15f)
            line(6.4f, 11.6f, 15.5f, 13.4f, Color(0xFF628C8A), 1.15f)
        }
        "steel_wool" -> {
            path(Color(0xFFB0B7C0)) {
                start(4.2f, 9.1f)
                curve(4.6f, 6.2f, 7.2f, 4.6f, 10f, 5.3f)
                curve(12f, 3.7f, 15.8f, 4.4f, 16.7f, 6.6f)
                curve(19.7f, 6.7f, 21.2f, 9.2f, 20.6f, 11.4f)
                curve(22.3f, 14.3f, 19.9f, 18f, 17.4f, 18.4f)
                curve(15.7f, 20.7f, 12.1f, 20.4f, 10.2f, 19.2f)
                curve(7.2f, 20.6f, 4.4f, 18.2f, 4f, 15.5f)
                curve(2f, 13.7f, 2.4f, 10.7f, 4.2f, 9.1f); close()
            }
            arc(36f, 257f, 7.1f, 8.1f, 9.8f, 7.1f, ink, 1.15f)
            arc(190f, 230f, 9f, 9.4f, 6.1f, 4.5f, Color(0xFFF0F4F4), 1.2f)
            arc(0f, 158f, 5.8f, 11.5f, 12.8f, 5.9f, ink, .9f)
        }
        "toilet_brush" -> { line(12f,2f,12f,15f,ink,2f);rect(7f,17f,10f,5f,pale,2f,true);repeat(7){i->val a=i*Math.PI/6;line(12f,15f,12f+(kotlin.math.cos(a)*6f).toFloat(),15f+(kotlin.math.sin(a)*5f).toFloat(),accent,1f)} }
        "storage_box" -> { rect(3f,8f,18f,12f,Color(0xFFE8F3F5),2f,true);rect(2f,6f,20f,5f,accent.copy(alpha=.28f),1f,true);rect(9f,12f,6f,3f,Color(0xFFF8FAFC),.7f,true) }
        "storage_bin" -> { rect(4f,5f,16f,16f,pale,2f,true);rect(3f,3f,18f,5f,accent.copy(alpha=.3f),1f,true);arc(180f,180f,8f,7f,8f,7f,ink,1.2f) }
        "hanger" -> { arc(190f,170f,9f,3f,7f,7f,ink,1.5f);path(Color.Transparent){moveTo(p(12f,9f).x,p(12f,9f).y);lineTo(p(3f,19f).x,p(3f,19f).y);lineTo(p(21f,19f).x,p(21f,19f).y);close()} }
        "drying_rack" -> { line(4f,5f,4f,22f,ink,1.8f);line(20f,5f,20f,22f,ink,1.8f);line(4f,7f,20f,7f,accent,2f);repeat(3){i->line(8f+i*4f,7f,8f+i*4f,15f);rect(6f+i*4f,15f,4f,5f,pale,1f,true)} }
        "hook" -> { line(12f,2f,12f,14f,accent,2.3f);arc(0f,190f,5f,8f,14f,13f,ink,2f);circle(12f,3f,2f,pale,true) }
        "screwdriver" -> { scope.rotate(-35f,p(12f,12f)){rect(3f,9f,9f,6f,accent.copy(alpha=.35f),3f,true);line(12f,12f,22f,12f,ink,2f);line(20f,10f,22f,12f,ink,1f)} }
        "wrench" -> { line(6f,19f,18f,7f,accent,2.8f);arc(70f,230f,13f,2f,8f,8f,ink,1.9f);circle(6f,19f,2.4f,pale,true) }
        "bedsheet" -> { rect(3f,5f,18f,15f,Color(0xFFF7F1EA),2f,true);repeat(3){i->line(5f,9f+i*4f,19f,9f+i*4f,accent.copy(alpha=.55f),.8f)};path(accent.copy(alpha=.28f)){moveTo(p(15f,5f).x,p(15f,5f).y);lineTo(p(21f,5f).x,p(21f,5f).y);lineTo(p(21f,11f).x,p(21f,11f).y);close()} }
        "duvet_cover" -> { rect(3f,4f,18f,17f,pale,3f,true);rect(6f,7f,12f,11f,Color(0xFFF8FAFC),2f,true);repeat(4){i->circle(8f+i*2.7f,12.5f,1f,accent.copy(alpha=.5f))};line(6f,18f,18f,18f,ink,.9f) }
        "cushion" -> { rect(4f,5f,16f,15f,accent.copy(alpha=.26f),5f,true);path(Color(0xFFF8FAFC).copy(alpha=.7f)){moveTo(p(12f,7f).x,p(12f,7f).y);cubicTo(p(15f,10f).x,p(15f,10f).y,p(15f,15f).x,p(15f,15f).y,p(12f,18f).x,p(12f,18f).y);cubicTo(p(9f,15f).x,p(9f,15f).y,p(9f,10f).x,p(9f,10f).y,p(12f,7f).x,p(12f,7f).y);close()};circle(12f,12.5f,1f,ink) }
        "bucket_basin" -> { path(accent.copy(alpha=.25f)){moveTo(p(5f,9f).x,p(5f,9f).y);lineTo(p(19f,9f).x,p(19f,9f).y);lineTo(p(17f,21f).x,p(17f,21f).y);lineTo(p(7f,21f).x,p(7f,21f).y);close()};arc(180f,180f,6f,2f,12f,13f,ink,1.5f);arc(0f,180f,2f,13f,20f,7f,accent,1.6f);line(5f,9f,19f,9f,ink,1.2f) }
        "umbrella" -> { arc(180f,180f,3f,4f,18f,14f,accent,1.8f);path(accent.copy(alpha=.22f)){moveTo(p(3f,11f).x,p(3f,11f).y);cubicTo(p(6f,4f).x,p(6f,4f).y,p(18f,4f).x,p(18f,4f).y,p(21f,11f).x,p(21f,11f).y);close()};line(12f,5f,12f,19f,ink,1.6f);arc(0f,180f,8f,16f,8f,6f,ink,1.6f);line(3f,11f,21f,11f,accent,1.2f) }
        "eye_mask" -> { path(accent.copy(alpha=.25f)){moveTo(p(3f,8f).x,p(3f,8f).y);cubicTo(p(7f,5f).x,p(7f,5f).y,p(10f,7f).x,p(10f,7f).y,p(12f,10f).x,p(12f,10f).y);cubicTo(p(14f,7f).x,p(14f,7f).y,p(17f,5f).x,p(17f,5f).y,p(21f,8f).x,p(21f,8f).y);lineTo(p(19f,17f).x,p(19f,17f).y);cubicTo(p(15f,20f).x,p(15f,20f).y,p(9f,20f).x,p(9f,20f).y,p(5f,17f).x,p(5f,17f).y);close()};arc(15f,150f,5f,9f,6f,6f,ink,1.2f);arc(15f,150f,13f,9f,6f,6f,ink,1.2f);line(3f,10f,1f,8f,accent,1.5f);line(21f,10f,23f,8f,accent,1.5f) }
        "cutting_board" -> { rect(4f,3f,16f,19f,Color(0xFFD7B17B).copy(alpha=.45f),3f,true);circle(12f,6f,1.5f,Color.Transparent,true);line(8f,10f,16f,18f,accent,1.5f) }
        "spatula" -> { line(12f,2f,12f,15f,ink,2f);path {moveTo(p(7f,14f).x,p(7f,14f).y);lineTo(p(17f,14f).x,p(17f,14f).y);lineTo(p(15f,22f).x,p(15f,22f).y);lineTo(p(9f,22f).x,p(9f,22f).y);close()} }
        "ladle" -> { line(15f,2f,10f,16f,ink,2f);circle(8f,18f,5f,pale,true) }
        "skimmer" -> { line(15f,2f,10f,15f,ink,2f);circle(8f,18f,5f,Color.Transparent,true);repeat(5){i->circle(6f+(i%3)*2f,16f+(i/3)*3f,.6f,accent)} }
        "peeler" -> { line(7f,21f,12f,10f,accent,2.5f);path(Color.Transparent){moveTo(p(7f,4f).x,p(7f,4f).y);lineTo(p(18f,4f).x,p(18f,4f).y);lineTo(p(14f,11f).x,p(14f,11f).y);lineTo(p(10f,11f).x,p(10f,11f).y);close()};line(9f,6f,16f,6f,ink,1.5f) }
        "plate" -> { circle(12f,13f,9f,Color(0xFFF8FAFC),true);circle(12f,13f,5.5f,pale,true);arc(0f,180f,7f,10f,10f,7f,accent,1.3f) }
        "dish" -> {
            path(Color(0xFF9CC6C6)) {
                start(3.2f, 11.8f); edge(20.8f, 11.8f)
                curve(18.5f, 16.9f, 16.2f, 19f, 12f, 19f)
                curve(7.8f, 19f, 5.5f, 16.9f, 3.2f, 11.8f); close()
            }
            path(Color(0xFFDBE9E2)) {
                start(3.2f, 11.8f)
                curve(6.3f, 6.9f, 17.7f, 6.9f, 20.8f, 11.8f)
                curve(17.7f, 16f, 6.3f, 16f, 3.2f, 11.8f); close()
            }
            arc(20f, 141f, 7.5f, 10.1f, 9f, 4.4f, Color(0xFF64918B), 1.15f)
        }
        "stove" -> { rect(3f,7f,18f,13f,pale,2f,true);repeat(2){i->circle(8f+i*8f,12f,3f,Color.Transparent,true);circle(8f+i*8f,12f,1.2f,accent)};repeat(3){i->line(6f+i*6f,20f,6f+i*6f,22f,ink,1.4f)} }
        "scraper" -> { line(17f,3f,12f,13f,ink,2f);path {moveTo(p(5f,12f).x,p(5f,12f).y);lineTo(p(14f,12f).x,p(14f,12f).y);lineTo(p(12f,21f).x,p(12f,21f).y);lineTo(p(7f,21f).x,p(7f,21f).y);close()};repeat(3){i->line(7f+i*2.3f,15f,7f+i*2.3f,19f,accent,.8f)} }
        "cutlery" -> { line(4f,4f,4f,10f,ink,1f);line(7f,4f,7f,10f,ink,1f);line(10f,4f,10f,10f,ink,1f);line(7f,10f,7f,21f,accent,1.8f);line(16f,3f,16f,21f,ink,1.8f);arc(180f,180f,12f,3f,8f,9f,accent,1.4f);line(21f,4f,21f,21f,accent,1.8f) }
        "special" -> {
            rect(3f, 3f, 18f, 18f, accent, 2f)
            rect(3f, 3f, 18f, 18f, ink.copy(alpha = .62f), 2f, true)
            text("★", 12f, 16f, 10f, android.graphics.Color.WHITE)
        }
        "other" -> {
            rect(3f, 3f, 18f, 18f, Color(0xFF4B7DD2).copy(alpha = .12f), 2f)
            rect(3f, 3f, 18f, 18f, Color(0xFF4B7DD2), 2f, true)
            text("★", 12f, 16f, 10f, android.graphics.Color.rgb(75, 125, 210))
        }
        "other_tool" -> {
            line(6f, 6f, 18.7f, 19.2f, ink, 2.8f)
            line(6f, 6f, 11.6f, 11.8f, Color(0xFFD0DADD), 1.5f)
            path(Color(0xFFF0BB72)) {
                start(13.7f, 13f); edge(19.7f, 18.8f)
                curve(21.5f, 20.6f, 19f, 22.3f, 17.5f, 20.9f)
                edge(11.7f, 15.2f); close()
            }
            path(Color(0xFFB2C4CB)) {
                start(4.1f, 17.7f); edge(13.9f, 8.1f)
                curve(13.5f, 5.6f, 15.3f, 3.7f, 18f, 3.5f)
                edge(16.4f, 6.2f); edge(18.2f, 8f); edge(20.7f, 6.6f)
                curve(20.5f, 9.4f, 18.4f, 11.1f, 15.9f, 10.7f)
                edge(6.6f, 20.3f)
                curve(5f, 21.9f, 2.5f, 19.2f, 4.1f, 17.7f); close()
            }
        }
        else -> squareSymbol("+")
    }

    fun fresh(kind: String) = when (kind) {
        "lemon" -> { path(Color(0xFFF2D94E)){moveTo(p(4f,12f).x,p(4f,12f).y);cubicTo(p(7f,3f).x,p(7f,3f).y,p(17f,3f).x,p(17f,3f).y,p(20f,12f).x,p(20f,12f).y);cubicTo(p(17f,21f).x,p(17f,21f).y,p(7f,21f).x,p(7f,21f).y,p(4f,12f).x,p(4f,12f).y);close()};arc(180f,130f,12f,1f,7f,6f,Color(0xFF62A85D),1.4f) }
        "durian" -> { path(Color(0xFFB6C35E).copy(alpha=.8f)){moveTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(14f,6f).x,p(14f,6f).y);lineTo(p(18f,4f).x,p(18f,4f).y);lineTo(p(18f,8f).x,p(18f,8f).y);lineTo(p(22f,9f).x,p(22f,9f).y);lineTo(p(19f,12f).x,p(19f,12f).y);lineTo(p(21f,16f).x,p(21f,16f).y);lineTo(p(17f,16f).x,p(17f,16f).y);lineTo(p(15f,21f).x,p(15f,21f).y);lineTo(p(12f,18f).x,p(12f,18f).y);lineTo(p(8f,21f).x,p(8f,21f).y);lineTo(p(7f,17f).x,p(7f,17f).y);lineTo(p(3f,16f).x,p(3f,16f).y);lineTo(p(5f,12f).x,p(5f,12f).y);lineTo(p(2f,9f).x,p(2f,9f).y);lineTo(p(7f,8f).x,p(7f,8f).y);lineTo(p(8f,4f).x,p(8f,4f).y);close()};repeat(5){i->circle(8f+(i%3)*4f,10f+(i/3)*5f,.8f,Color(0xFF7C8738))} }
        "tomato" -> { circle(12f,13f,8f,Color(0xFFE85F57).copy(alpha=.8f),true);repeat(5){i->val a=Math.toRadians(i*72.0);line(12f,7f,12f+(kotlin.math.cos(a)*5f).toFloat(),7f+(kotlin.math.sin(a)*3f).toFloat(),Color(0xFF58A65A),1.6f)};line(12f,7f,13f,3f,Color(0xFF58A65A),1.8f) }
        "eggplant" -> { path(Color(0xFF7F5AA8).copy(alpha=.82f)){moveTo(p(8f,6f).x,p(8f,6f).y);cubicTo(p(3f,9f).x,p(3f,9f).y,p(6f,21f).x,p(6f,21f).y,p(13f,21f).x,p(13f,21f).y);cubicTo(p(20f,20f).x,p(20f,20f).y,p(18f,9f).x,p(18f,9f).y,p(13f,6f).x,p(13f,6f).y);close()};path(Color(0xFF59A45D)){moveTo(p(7f,7f).x,p(7f,7f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(17f,7f).x,p(17f,7f).y);lineTo(p(12f,8f).x,p(12f,8f).y);close()};line(12f,3f,15f,1f,Color(0xFF59A45D),1.4f) }
        "deli" -> { rect(3f,9f,18f,10f,Color(0xFFD8A76B).copy(alpha=.35f),2f,true);repeat(4){i->circle(6f+i*4f,12f+(i%2)*3f,2.2f,listOf(Color(0xFFAE684A),Color(0xFF6E9A55),Color(0xFFE29A55),Color(0xFF8C5E46))[i],true)};line(4f,19f,20f,19f,accent,1.5f) }
        "greens" -> {
            path(Color(0xFF72AA7B)) {
                start(12f, 19.2f)
                curve(6.2f, 19.3f, 3.5f, 14.1f, 4.1f, 9f)
                curve(8.9f, 8.8f, 12.6f, 12f, 12f, 19.2f); close()
            }
            path(Color(0xFF9FC37E)) {
                start(11.7f, 18.6f)
                curve(11.2f, 12f, 14.9f, 8.2f, 20.1f, 8.8f)
                curve(20.8f, 13.6f, 17.7f, 18.6f, 11.7f, 18.6f); close()
            }
            path(Color(0xFFBDD497)) {
                start(12f, 18f)
                curve(8.1f, 13.5f, 7.7f, 7.1f, 12f, 4.2f)
                curve(16.3f, 7.1f, 15.9f, 13.5f, 12f, 18f); close()
            }
            line(12f, 9f, 12f, 20.6f, Color(0xFF537858), 1.2f)
        }
        "chili" -> { repeat(2){i->path(if(i==0)Color(0xFFE95C4D) else Color(0xFF63A957)){moveTo(p(4f+i*4f,8f+i*4f).x,p(4f+i*4f,8f+i*4f).y);cubicTo(p(12f+i*2f,6f+i*3f).x,p(12f+i*2f,6f+i*3f).y,p(19f,12f+i*2f).x,p(19f,12f+i*2f).y,p(20f,19f).x,p(20f,19f).y);cubicTo(p(13f,16f+i*2f).x,p(13f,16f+i*2f).y,p(7f+i*2f,14f+i*2f).x,p(7f+i*2f,14f+i*2f).y,p(4f+i*4f,8f+i*4f).x,p(4f+i*4f,8f+i*4f).y);close()};line(4f+i*4f,8f+i*4f,2f+i*4f,4f+i*3f,Color(0xFF4F914F),1.5f)} }
        "cabbage" -> {
            path(Color(0xFFB8CC85)) {
                start(12f, 3.7f)
                curve(17.7f, 3.7f, 21f, 8.7f, 20.5f, 14f)
                curve(20.2f, 18.5f, 16.4f, 21.2f, 12f, 21.2f)
                curve(7.6f, 21.2f, 3.8f, 18.5f, 3.5f, 14f)
                curve(3f, 8.7f, 6.3f, 3.7f, 12f, 3.7f); close()
            }
            val ribs = Path().apply {
                start(6.1f, 8.5f); curve(6.1f, 13.7f, 8.6f, 17.3f, 12f, 20f)
                start(17.9f, 8.5f); curve(17.9f, 13.7f, 15.4f, 17.3f, 12f, 20f)
                start(12f, 7f); edge(12f, 20f)
            }
            scope.drawPath(ribs, Color(0xFF54785A), style = categoryMarkerStroke(u, 1.15f))
        }
        "lettuce" -> {
            path(Color(0xFF88BF8B)) {
                start(8.1f, 19.4f)
                curve(4.1f, 19.2f, 2.8f, 16.2f, 4.4f, 13.6f)
                curve(1.8f, 10.8f, 4.4f, 8.6f, 6.2f, 8.6f)
                curve(5.7f, 4.2f, 9.7f, 2.4f, 12f, 5.1f)
                curve(14.6f, 2.4f, 18.6f, 4.2f, 17.9f, 8.6f)
                curve(20.3f, 8.8f, 22f, 11f, 19.8f, 13.6f)
                curve(21.3f, 16.2f, 19.6f, 19.2f, 15.9f, 19.4f)
                curve(14.8f, 22f, 9.2f, 22f, 8.1f, 19.4f); close()
            }
            val rib = Color(0xFFF1E6B8)
            line(12f, 8f, 12f, 18f, rib, 1.5f)
            line(7.7f, 11.6f, 12f, 15.6f, rib, 1.2f)
            line(16.3f, 11.6f, 12f, 15.6f, rib, 1.2f)
        }
        "youcai" -> {
            path(Color(0xFF689D69)) {
                start(11.6f, 14.6f)
                curve(6.3f, 15.1f, 3.1f, 10.4f, 3.8f, 5.5f)
                curve(9.4f, 4.4f, 13.2f, 9f, 11.6f, 14.6f); close()
            }
            path(Color(0xFF78AB72)) {
                start(12.4f, 14.6f)
                curve(17.7f, 15.1f, 20.9f, 10.4f, 20.2f, 5.5f)
                curve(14.6f, 4.4f, 10.8f, 9f, 12.4f, 14.6f); close()
            }
            path(Color(0xFFDEE3A7)) {
                start(8.1f, 11.5f); edge(12f, 15.1f); edge(15.9f, 11.5f)
                curve(16.2f, 16.2f, 15.2f, 20.9f, 12f, 21.3f)
                curve(8.8f, 20.9f, 7.8f, 16.2f, 8.1f, 11.5f); close()
            }
        }
        "water_spinach" -> {
            path(Color(0xFF78AB75)) {
                start(10.2f, 17.5f)
                curve(6.4f, 17.3f, 3.6f, 12.3f, 3.5f, 7.6f)
                curve(5.1f, 9.7f, 11.6f, 11f, 10.2f, 17.5f); close()
            }
            path(Color(0xFF9BC787)) {
                start(12.5f, 16.5f)
                curve(10.5f, 10.6f, 13.8f, 6.3f, 16.3f, 3.4f)
                curve(16.7f, 8.3f, 18.1f, 14f, 12.5f, 16.5f); close()
            }
            path(Color(0xFF6AA574)) {
                start(14.7f, 19.3f)
                curve(15.4f, 14.5f, 19.5f, 12.9f, 21.2f, 9.6f)
                curve(22f, 14.6f, 20.1f, 19.3f, 14.7f, 19.3f); close()
            }
            val stem = Color(0xFF527A54)
            line(10.2f, 17f, 12.7f, 21.8f, stem)
            line(13.1f, 15.8f, 12.7f, 21.8f, stem)
            line(15.7f, 18.5f, 12.7f, 21.8f, stem)
        }
        "celery" -> {
            path(Color(0xFFBDD192)) {
                start(9.6f, 21f); edge(6.2f, 8.2f); edge(9.7f, 6.6f); edge(12f, 15f)
                edge(13.4f, 6.2f); edge(17.2f, 7.4f); edge(15f, 21f); close()
            }
            circle(6.9f, 6.6f, 3f, Color(0xFF83AF74), true)
            circle(15.4f, 5.9f, 3.1f, Color(0xFF83AF74), true)
            circle(18.6f, 8.1f, 2.2f, Color(0xFF9EC283), true)
            line(9.5f, 17.5f, 15.6f, 17.5f, Color(0xFFD09C68), 1.65f)
        }
        "chive" -> {
            path(Color(0xFF7DAD79)) {
                start(9.8f, 21.4f)
                curve(7.9f, 14.3f, 6.6f, 9.9f, 3.5f, 5.4f)
                curve(8.6f, 7.2f, 11.6f, 13.3f, 12.3f, 20.6f)
                curve(12.7f, 11.9f, 15.6f, 6.8f, 20.7f, 4.4f)
                curve(17.8f, 9.2f, 15.6f, 15.8f, 14.9f, 21.4f); close()
            }
            path(Color(0xFFA4C98B)) {
                start(11f, 21.5f)
                curve(10.8f, 15.8f, 10.8f, 8.8f, 11.8f, 3.7f)
                curve(14f, 8.4f, 14.4f, 15.1f, 13.5f, 21.5f); close()
            }
            line(9f, 18f, 15.4f, 18f, Color(0xFFDBAF76), 1.9f)
        }
        "shiitake" -> { path(Color(0xFF9A674D)){moveTo(p(3f,11f).x,p(3f,11f).y);cubicTo(p(4f,1f).x,p(4f,1f).y,p(20f,1f).x,p(20f,1f).y,p(21f,11f).x,p(21f,11f).y);close()};rect(9f,10f,6f,11f,Color(0xFFE5C5A1),2f,true);arc(180f,180f,6f,7f,12f,8f,Color(0xFF714633),1.4f) }
        "mushroom" -> {
            // A pale button mushroom: round white cap, visible gills and a thick short stem.
            val cap = Path().apply {
                moveTo(p(3f, 12f).x, p(3f, 12f).y)
                cubicTo(p(3.5f, 3f).x, p(3.5f, 3f).y, p(20.5f, 3f).x, p(20.5f, 3f).y, p(21f, 12f).x, p(21f, 12f).y)
                cubicTo(p(17f, 14.5f).x, p(17f, 14.5f).y, p(7f, 14.5f).x, p(7f, 14.5f).y, p(3f, 12f).x, p(3f, 12f).y)
                close()
            }
            scope.drawPath(cap, Color(0xFFF2E8D5))
            scope.drawPath(cap, ink, style = Stroke(1.25f * u, cap = StrokeCap.Round))
            arc(8f, 164f, 5.5f, 9f, 13f, 6f, Color(0xFFC7A97B), 1f)
            repeat(5) { index -> line(8f + index * 2f, 12f, 9f + index * 1.5f, 14f, Color(0xFFB89B72), .65f) }
            val stem = Path().apply {
                moveTo(p(9f, 13f).x, p(9f, 13f).y)
                cubicTo(p(10f, 16f).x, p(10f, 16f).y, p(8f, 20f).x, p(8f, 20f).y, p(7f, 21f).x, p(7f, 21f).y)
                cubicTo(p(10f, 23f).x, p(10f, 23f).y, p(14f, 23f).x, p(14f, 23f).y, p(17f, 21f).x, p(17f, 21f).y)
                cubicTo(p(16f, 20f).x, p(16f, 20f).y, p(14f, 16f).x, p(14f, 16f).y, p(15f, 13f).x, p(15f, 13f).y)
                close()
            }
            scope.drawPath(stem, Color(0xFFFFF7E7))
            scope.drawPath(stem, ink, style = Stroke(1.25f * u, cap = StrokeCap.Round))
            line(9f, 20f, 15f, 20f, Color(0xFFD5BE96), .8f)
        }
        "enoki" -> {
            val tops = listOf(6.2f to 7.7f, 10.1f to 5.2f, 14.3f to 7.2f, 18.5f to 9.2f)
            for ((index, top) in tops.withIndex()) {
                val (x, y) = top
                val bottom = 11f + index * 1.2f
                line(bottom, 20.4f, x, y, ink, 2.7f)
                line(bottom, 20.4f, x, y, Color(0xFFFCE7B8), 1.4f)
            }
            for ((x, y) in tops) circle(x, y, 1.7f, Color(0xFFE7BC83), true)
        }
        "tofu" -> {
            // A high-contrast three-dimensional tofu block remains visible on pale themes.
            val shadow = Path().apply {
                moveTo(p(6f, 19f).x, p(6f, 19f).y); lineTo(p(14f, 22f).x, p(14f, 22f).y)
                lineTo(p(21f, 18f).x, p(21f, 18f).y); lineTo(p(13f, 16f).x, p(13f, 16f).y); close()
            }
            scope.drawPath(shadow, Color(0xFF8C765A).copy(alpha = .18f))
            val top = Path().apply {
                moveTo(p(4f, 8f).x, p(4f, 8f).y); lineTo(p(12f, 4f).x, p(12f, 4f).y)
                lineTo(p(20f, 8f).x, p(20f, 8f).y); lineTo(p(12f, 12f).x, p(12f, 12f).y); close()
            }
            val front = Path().apply {
                moveTo(p(4f, 8f).x, p(4f, 8f).y); lineTo(p(12f, 12f).x, p(12f, 12f).y)
                lineTo(p(12f, 20f).x, p(12f, 20f).y); lineTo(p(4f, 16f).x, p(4f, 16f).y); close()
            }
            val side = Path().apply {
                moveTo(p(12f, 12f).x, p(12f, 12f).y); lineTo(p(20f, 8f).x, p(20f, 8f).y)
                lineTo(p(20f, 16f).x, p(20f, 16f).y); lineTo(p(12f, 20f).x, p(12f, 20f).y); close()
            }
            scope.drawPath(top, Color(0xFFFFF2BF)); scope.drawPath(front, Color(0xFFF1DCA2)); scope.drawPath(side, Color(0xFFDDBF7B))
            listOf(top, front, side).forEach { scope.drawPath(it, ink, style = Stroke(1.25f * u, cap = StrokeCap.Round)) }
            listOf(8f to 8f, 12f to 7f, 15.5f to 8.5f).forEach { (x, y) -> circle(x, y, .7f, Color(0xFFC6A463)) }
        }
        "yuba" -> {
            path(Color(0xFFE1BC77)) {
                start(3.1f, 16.2f); edge(16.5f, 4.3f); edge(20.4f, 6.1f)
                edge(20.9f, 10.1f); edge(7.5f, 21.2f); edge(3.3f, 19.8f); close()
            }
            line(5.4f, 17.4f, 17.7f, 6.6f, Color(0xFF9A693F), 1.05f)
            line(7.3f, 19.3f, 19.4f, 8.6f, Color(0xFFFFDF94), 1.35f)
            line(9.5f, 11.1f, 13.5f, 15.1f, Color(0xFFA78055), 1.2f)
        }
        "other" -> {
            // Mixed-produce basket, used only by “其他生鲜”.
            val leaf = Path().apply {
                moveTo(p(6f, 10f).x, p(6f, 10f).y)
                cubicTo(p(4f, 4f).x, p(4f, 4f).y, p(10f, 3f).x, p(10f, 3f).y, p(11f, 10f).x, p(11f, 10f).y)
                cubicTo(p(13f, 3f).x, p(13f, 3f).y, p(19f, 4f).x, p(19f, 4f).y, p(17f, 11f).x, p(17f, 11f).y)
                close()
            }
            scope.drawPath(leaf, Color(0xFF66AE62)); scope.drawPath(leaf, ink, style = Stroke(.9f * u))
            circle(8f, 11f, 2.7f, Color(0xFFE65D54)); circle(15f, 11f, 2.6f, Color(0xFFF2B63D))
            val basket = Path().apply {
                moveTo(p(3f, 12f).x, p(3f, 12f).y); lineTo(p(21f, 12f).x, p(21f, 12f).y)
                lineTo(p(18f, 21f).x, p(18f, 21f).y); lineTo(p(6f, 21f).x, p(6f, 21f).y); close()
            }
            scope.drawPath(basket, Color(0xFFD59A4A)); scope.drawPath(basket, ink, style = Stroke(1.25f * u))
            repeat(3) { index -> line(7f + index * 5f, 13f, 8f + index * 4f, 20f, Color(0xFF9A6934), .85f) }
            line(5f, 16f, 19f, 16f, Color(0xFFF0C477), 1f)
            arc(180f, 180f, 7f, 6f, 10f, 12f, Color(0xFF8A6137), 1.2f)
        }
        else -> { repeat(3){i->rect(3f+i*2f,6f+i*2f,15f,12f,Color(0xFFF4D991).copy(alpha=.65f),1f,true)};line(6f,12f,18f,12f,accent,1f) }
    }

    fun housing(kind: String) = when (kind) {
        "rent" -> {
            path { moveTo(p(3f,11f).x,p(3f,11f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(21f,11f).x,p(21f,11f).y) }
            rect(6f,10f,12f,11f,pale,1f,true);rect(10f,15f,4f,6f,accent.copy(alpha=.35f),.5f,true)
            circle(18f,16f,2.2f,Color.Transparent,true);line(20f,16f,23f,16f,accent,1.8f);line(22f,16f,22f,19f,accent,1.4f)
        }
        "mortgage" -> {
            rect(4f,5f,13f,16f,pale,1f,true);repeat(3){r->repeat(2){c->rect(7f+c*5f,8f+r*4f,2.5f,2f,accent.copy(alpha=.32f),.3f)}}
            circle(18f,17f,4.5f,Color(0xFFFFD46A),true);line(18f,14f,18f,20f,ink,1.2f);arc(90f,180f,15.5f,14.5f,5f,3f,ink,1f)
        }
        "heating" -> {
            rect(4f,8f,16f,11f,pale,2f,true);repeat(4){i->line(7f+i*3.3f,9f,7f+i*3.3f,18f,accent,1.5f)}
            line(3f,11f,3f,20f,ink,1.4f);line(21f,11f,21f,20f,ink,1.4f)
            repeat(3){i->arc(180f,150f,6f+i*5f,2f,4f,7f,Color(0xFFF08A4B),1.2f)}
        }
        "property" -> {
            rect(5f,3f,14f,18f,pale,1f,true);repeat(3){r->repeat(2){c->rect(8f+c*6f,6f+r*4f,3f,2f,accent.copy(alpha=.35f),.4f)}}
            rect(10f,17f,4f,4f,ink.copy(alpha=.55f),.4f);circle(3f,17f,2f,Color(0xFF75B979));line(3f,19f,3f,22f,Color(0xFF5A8E61),1.4f)
        }
        "garbage" -> {
            rect(3f,10f,12f,8f,accent.copy(alpha=.28f),1.5f,true);path(pale){moveTo(p(15f,12f).x,p(15f,12f).y);lineTo(p(19f,12f).x,p(19f,12f).y);lineTo(p(22f,16f).x,p(22f,16f).y);lineTo(p(22f,18f).x,p(22f,18f).y);lineTo(p(15f,18f).x,p(15f,18f).y);close()}
            circle(7f,19f,2f,ink);circle(18f,19f,2f,ink);rect(5f,4f,8f,6f,Color(0xFF77A878).copy(alpha=.4f),1f,true);line(4f,4f,14f,4f,ink,1.4f)
        }
        "other" -> {
            path { moveTo(p(3f,11f).x,p(3f,11f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(21f,11f).x,p(21f,11f).y) }
            rect(6f,10f,12f,11f,pale,1f,true);text("★",12f,18f,7f)
        }
        "carpet" -> { path {moveTo(p(4f,7f).x,p(4f,7f).y);lineTo(p(20f,5f).x,p(20f,5f).y);lineTo(p(20f,18f).x,p(20f,18f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};repeat(4){i->line(7f+i*3f,7f,7f+i*3f,19f,accent,.8f)};repeat(5){i->line(4f+i*4f,20f,4f+i*4f,23f,ink,.8f)} }
        "light_repair" -> { circle(10f,9f,6f,Color(0xFFFFD86A).copy(alpha=.45f),true);line(7f,15f,13f,15f,ink,2f);line(8f,18f,12f,18f,ink,2f);line(14f,20f,21f,13f,accent,2f);arc(70f,230f,17f,9f,6f,6f,ink,1.4f) }
        "curtain" -> { line(3f,4f,21f,4f,ink,2f);path(accent.copy(alpha=.28f)){moveTo(p(5f,5f).x,p(5f,5f).y);cubicTo(p(10f,10f).x,p(10f,10f).y,p(5f,16f).x,p(5f,16f).y,p(8f,22f).x,p(8f,22f).y);lineTo(p(3f,22f).x,p(3f,22f).y);lineTo(p(3f,5f).x,p(3f,5f).y);close()};path(pale){moveTo(p(19f,5f).x,p(19f,5f).y);cubicTo(p(14f,10f).x,p(14f,10f).y,p(19f,16f).x,p(19f,16f).y,p(16f,22f).x,p(16f,22f).y);lineTo(p(21f,22f).x,p(21f,22f).y);lineTo(p(21f,5f).x,p(21f,5f).y);close()} }
        else -> { rect(4f,4f,16f,17f,Color.Transparent,1f,true);repeat(4){i->line(6f+i*4f,5f,6f+i*4f,20f,accent,.8f)};repeat(3){i->line(5f,8f+i*4f,19f,8f+i*4f,ink,.7f)} }
    }

    fun fruit(kind: String) = when (kind) {
        "orange" -> {
            circle(10f, 13.5f, 6.8f, Color(0xFFF4A85A), true)
            line(10f, 6.8f, 11.2f, 3.7f, ink, 1.3f)
            path(Color(0xFF82B878)) {
                start(10.6f, 6.2f)
                curve(12.4f, 3.3f, 15.2f, 2.8f, 17.4f, 3.9f)
                curve(15.8f, 6.4f, 13.3f, 7.1f, 10.6f, 6.2f); close()
            }
            circle(17.1f, 15.6f, 4.4f, Color(0xFFFFD48D), true)
            line(17.1f, 12.9f, 17.1f, 18.3f, Color(0xFFC7753A), .85f)
            line(14.4f, 15.6f, 19.8f, 15.6f, Color(0xFFC7753A), .85f)
        }
        "peach" -> {
            path(Color(0xFFF4AC9D)) {
                start(12f, 7.1f)
                curve(7.3f, 4.4f, 2.9f, 7.9f, 4.3f, 13.9f)
                curve(5.2f, 17.5f, 9.8f, 20.2f, 12f, 21f)
                curve(14.4f, 20f, 18.8f, 17.8f, 19.7f, 13.9f)
                curve(21.1f, 7.9f, 16.7f, 4.4f, 12f, 7.1f); close()
            }
            val crease = Path().apply {
                start(12f, 7.5f); curve(15.4f, 10.9f, 15.1f, 15.2f, 12.2f, 18.2f)
            }
            scope.drawPath(crease, Color(0xFFB96C72), style = categoryMarkerStroke(u, 1.1f))
            path(Color(0xFF90BB82)) {
                start(11.9f, 6.3f)
                curve(13.2f, 3.4f, 16.1f, 2.8f, 18.6f, 3.5f)
                curve(16.6f, 6.6f, 13.5f, 7.6f, 11.9f, 6.3f); close()
            }
        }
        "pear" -> {
            line(12f, 6.6f, 14.2f, 2.9f)
            path(Color(0xFFECC974)) {
                start(12f, 5.7f)
                curve(15.9f, 5.7f, 15.4f, 10.3f, 17.5f, 12f)
                curve(21.5f, 15.7f, 19.3f, 20.8f, 13.4f, 21.3f)
                curve(7f, 21.7f, 3.2f, 18.6f, 5.9f, 13.9f)
                curve(8.8f, 10.8f, 8.3f, 6.1f, 12f, 5.7f); close()
            }
            arc(143f, 122f, 7.4f, 13.1f, 5.9f, 6.9f, Color(0xFFFFEAAA), 1.25f)
            circle(15.2f, 17.4f, .65f, Color(0xFFAF7E47))
            circle(16.8f, 15.6f, .55f, Color(0xFFAF7E47))
        }
        "melon" -> {
            path(Color(0xFF9AB761)) {
                start(3.1f, 12.7f)
                curve(6.5f, 23.5f, 17.5f, 23.5f, 20.9f, 12.7f); close()
            }
            path(Color(0xFFF5BD71)) {
                start(3.1f, 12.7f)
                curve(5f, 7.8f, 8.5f, 5.3f, 12f, 5.3f)
                curve(15.5f, 5.3f, 19f, 7.8f, 20.9f, 12.7f)
                curve(17.8f, 18.3f, 6.2f, 18.3f, 3.1f, 12.7f); close()
            }
            arc(3f, 174f, 7.2f, 8.7f, 9.6f, 6.9f, Color(0xFFFFE4A1), 1.25f)
            val seed = Color(0xFF8B6343)
            line(9.1f, 10.8f, 10.1f, 12.1f, seed, .9f)
            line(12f, 10.3f, 12f, 11.9f, seed, .9f)
            line(14.9f, 10.8f, 13.9f, 12.1f, seed, .9f)
        }
        "dragon" -> {
            path(Color(0xFFE988A4)) {
                start(12f, 4.6f)
                curve(6f, 4.8f, 3.3f, 8.9f, 4.7f, 14.9f)
                curve(5.8f, 19.5f, 9.7f, 21.4f, 12f, 21.4f)
                curve(14.3f, 21.4f, 18.2f, 19.5f, 19.3f, 14.9f)
                curve(20.7f, 8.9f, 18f, 4.8f, 12f, 4.6f); close()
            }
            path(Color(0xFF93B785)) {
                start(11.9f, 8.7f); edge(7.4f, 3.4f)
                curve(9.5f, 3.1f, 10.6f, 4.2f, 11.9f, 5f)
                curve(13.3f, 3.8f, 14.9f, 3.4f, 16.6f, 3.5f); close()
            }
            path(Color(0xFF91B782)) {
                start(7.8f, 15f); edge(3.7f, 10.4f)
                curve(6.1f, 10f, 8f, 12.1f, 7.8f, 15f); close()
            }
            path(Color(0xFF91B782)) {
                start(15.4f, 16.1f); edge(19.8f, 11.3f)
                curve(17.1f, 11.1f, 15.3f, 13.1f, 15.4f, 16.1f); close()
            }
            line(11.4f, 11.8f, 11.4f, 14.3f, Color(0xFFFFC0C9), 1.45f)
        }
        "green_grapes" -> {
            val grapeGreen = Color(0xFF78B84F)
            val grapeLight = Color(0xFFA7D66F)
            val positions = listOf(
                9f to 8f, 13f to 8f, 17f to 9f,
                7f to 12f, 11f to 12f, 15f to 13f,
                9f to 16f, 13f to 17f, 11f to 20f
            )
            positions.forEachIndexed { index, (x, y) ->
                circle(x, y, 2.45f, if (index % 2 == 0) grapeGreen else grapeLight)
                circle(x - .7f, y - .7f, .55f, Color(0xFFEAF5C8).copy(alpha = .78f))
            }
            line(12f, 6f, 14f, 2f, Color(0xFF4D873F), 1.7f)
            path(Color(0xFF64A84A)) {
                moveTo(p(14f, 4f).x, p(14f, 4f).y)
                cubicTo(p(18f, 1f).x, p(18f, 1f).y, p(21f, 3f).x, p(21f, 3f).y, p(15f, 6f).x, p(15f, 6f).y)
                close()
            }
        }
        "pineapple" -> {
            // Golden, diamond-textured fruit with the unmistakable spiky crown.
            path(Color(0xFFF1BD3D)) {
                moveTo(p(7f, 9f).x, p(7f, 9f).y)
                cubicTo(p(7f, 4f).x, p(7f, 4f).y, p(17f, 4f).x, p(17f, 4f).y, p(17f, 9f).x, p(17f, 9f).y)
                lineTo(p(18.5f, 18f).x, p(18.5f, 18f).y)
                cubicTo(p(16f, 22f).x, p(16f, 22f).y, p(8f, 22f).x, p(8f, 22f).y, p(5.5f, 18f).x, p(5.5f, 18f).y)
                close()
            }
            repeat(3) { i -> line(7f, 9f + i * 4f, 17f, 13f + i * 4f, Color(0xFFC98D24), .8f) }
            repeat(3) { i -> line(17f, 9f + i * 4f, 7f, 13f + i * 4f, Color(0xFFD49B2B), .8f) }
            path(Color(0xFF4E9B56)) {
                moveTo(p(12f, 7f).x, p(12f, 7f).y); lineTo(p(7f, 1f).x, p(7f, 1f).y)
                lineTo(p(11f, 4f).x, p(11f, 4f).y); lineTo(p(12f, 0f).x, p(12f, 0f).y)
                lineTo(p(13f, 4f).x, p(13f, 4f).y); lineTo(p(18f, 1f).x, p(18f, 1f).y)
                lineTo(p(14f, 7f).x, p(14f, 7f).y); close()
            }
        }
        "jackfruit" -> {
            // Jackfruit is larger and oblong, with a dense green knobbled skin rather than a crown.
            path(Color(0xFF9DB64D)) {
                moveTo(p(5f, 9f).x, p(5f, 9f).y)
                cubicTo(p(7f, 3f).x, p(7f, 3f).y, p(18f, 4f).x, p(18f, 4f).y, p(20f, 10f).x, p(20f, 10f).y)
                cubicTo(p(22f, 17f).x, p(22f, 17f).y, p(15f, 22f).x, p(15f, 22f).y, p(8f, 20f).x, p(8f, 20f).y)
                cubicTo(p(3f, 18f).x, p(3f, 18f).y, p(3f, 13f).x, p(3f, 13f).y, p(5f, 9f).x, p(5f, 9f).y)
                close()
            }
            repeat(12) { i ->
                val x = 7f + (i % 4) * 3.4f + if (i / 4 == 1) 1f else 0f
                val y = 9f + (i / 4) * 4.2f
                path(Color(0xFFD5D466).copy(alpha = .9f)) {
                    moveTo(p(x, y - 1.2f).x, p(x, y - 1.2f).y)
                    lineTo(p(x + 1.2f, y).x, p(x + 1.2f, y).y)
                    lineTo(p(x, y + 1.2f).x, p(x, y + 1.2f).y)
                    lineTo(p(x - 1.2f, y).x, p(x - 1.2f, y).y)
                    close()
                }
            }
            line(6f, 8f, 3f, 4f, Color(0xFF557F3E), 2.1f)
            path(Color(0xFF5D9B4A)) {
                moveTo(p(4f, 5f).x, p(4f, 5f).y)
                cubicTo(p(1f, 1f).x, p(1f, 1f).y, p(8f, 1f).x, p(8f, 1f).y, p(6f, 6f).x, p(6f, 6f).y)
                close()
            }
        }
        else -> { circle(12f,13f,8f,Color(0xFF8EB85B));circle(12f,13f,5f,Color(0xFFB9D96C));repeat(8){i->val a=i*Math.PI/4;circle(12f+(kotlin.math.cos(a)*3f).toFloat(),13f+(kotlin.math.sin(a)*3f).toFloat(),.5f,ink)} }
    }

    fun meat(kind: String) = when (kind) {
        "pork", "beef", "lamb" -> animalMeat(kind)
        "belly" -> { rect(3f,6f,18f,13f,Color(0xFFF2A8A1),3f,true);repeat(3){i->arc(190f,160f,4f,8f+i*3f,16f,4f,Color(0xFFFFE7D9),2.2f)} }
        "brisket" -> steak(Color(0xFFB95E55), false)
        "chop" -> steak(Color(0xFFD78475), true)
        "chicken" -> { path(Color(0xFFF0B19E)){moveTo(p(5f,12f).x,p(5f,12f).y);cubicTo(p(5f,3f).x,p(5f,3f).y,p(18f,3f).x,p(18f,3f).y,p(19f,12f).x,p(19f,12f).y);cubicTo(p(19f,21f).x,p(19f,21f).y,p(5f,21f).x,p(5f,21f).y,p(5f,12f).x,p(5f,12f).y);close()};line(12f,5f,12f,19f,Color(0xFFFFE4D5),2f) }
        else -> { path(Color(0xFFB77A69)){moveTo(p(5f,8f).x,p(5f,8f).y);cubicTo(p(10f,2f).x,p(10f,2f).y,p(20f,8f).x,p(20f,8f).y,p(18f,15f).x,p(18f,15f).y);cubicTo(p(15f,22f).x,p(15f,22f).y,p(4f,19f).x,p(4f,19f).y,p(5f,8f).x,p(5f,8f).y);close()};line(18f,15f,22f,20f,Color(0xFFFFE9D3),3f);circle(22f,20f,2f,Color(0xFFFFE9D3),true) }
    }

    private fun highSpeedTrain() {
        val body = Path().apply {
            moveTo(p(2f,15f).x,p(2f,15f).y);lineTo(p(5f,8f).x,p(5f,8f).y)
            lineTo(p(17f,8f).x,p(17f,8f).y);cubicTo(p(20f,9f).x,p(20f,9f).y,p(22f,12f).x,p(22f,12f).y,p(22f,15f).x,p(22f,15f).y)
            lineTo(p(20f,18f).x,p(20f,18f).y);lineTo(p(3f,18f).x,p(3f,18f).y);close()
        }
        scope.drawPath(body,pale);scope.drawPath(body,ink,style=Stroke(1.2f*u,cap=StrokeCap.Round))
        repeat(4){i->rect(6f+i*3.4f,10f,2.4f,3.1f,accent.copy(alpha=.4f),.7f,true)}
        line(3f,15.5f,21f,15.5f,accent,1.8f);line(2f,21f,22f,21f,ink,1.5f)
        repeat(2){i->circle(8f+i*9f,19f,1.4f,ink)}
    }
    private fun train(kind: String) {
        if (kind == "metro") arc(180f,180f,3f,1f,18f,20f,accent,1.5f)
        rect(5f,3f,14f,16f,pale,3f,true);rect(7f,6f,10f,6f,accent.copy(alpha=.35f),1f,true)
        line(8f,19f,5f,23f);line(16f,19f,19f,23f);line(7f,22f,17f,22f)
        circle(9f,16f,1f,ink);circle(15f,16f,1f,ink)
        if(kind=="metro") text("M",12f,11f,5f) else {
            repeat(3){i->line(9f+i*3f,7f,9f+i*3f,11f,ink,.75f)}
            line(8f,14f,16f,14f,accent,1.2f)
        }
    }
    private fun bus(coach: Boolean) {
        if (coach) {
            val body = Path().apply {
                moveTo(p(3f,8f).x,p(3f,8f).y);lineTo(p(18f,6f).x,p(18f,6f).y)
                cubicTo(p(21f,7f).x,p(21f,7f).y,p(22f,11f).x,p(22f,11f).y,p(21f,17f).x,p(21f,17f).y)
                lineTo(p(4f,17f).x,p(4f,17f).y);close()
            }
            scope.drawPath(body,pale);scope.drawPath(body,ink,style=Stroke(1.2f*u,cap=StrokeCap.Round))
            repeat(3){i->rect(6f+i*4.2f,8f,3.2f,4.5f,accent.copy(alpha=.3f),.7f,true)}
            rect(6f,14f,10f,2.5f,Color(0xFFF8FAFC),.4f,true);line(16f,14f,20f,14f,accent,1.2f)
        } else {
            rect(3f,5f,18f,14f,pale,3f,true);rect(5f,7f,14f,6f,accent.copy(alpha=.28f),1f,true)
            repeat(4){i->line(7f+i*3.2f,7f,7f+i*3.2f,13f)}
            rect(16f,13f,3f,6f,Color(0xFFF8FAFC),.5f,true);line(5f,15f,14f,15f,accent,1.2f)
        }
        circle(7f,19f,2f,ink);circle(17f,19f,2f,ink)
    }
    private fun transitCard(metro: Boolean) {
        rect(2f,4f,20f,16f,Color(0xFFF8FAFC),2.2f,true)
        rect(4f,6f,5f,4f,accent.copy(alpha=.38f),.7f,true)
        repeat(2){i->line(5f+i*2f,6f,5f+i*2f,10f,ink,.55f)}
        if (metro) {
            arc(180f,180f,11f,7f,8f,10f,accent,1.5f);text("M",15f,15f,5.5f)
            line(11f,17f,19f,17f,ink,1f)
        } else {
            rect(11f,8f,9f,7f,pale,1.5f,true);rect(12.5f,9f,6f,2.5f,accent.copy(alpha=.35f),.5f,true)
            circle(13f,15f,1f,ink);circle(18f,15f,1f,ink)
        }
        line(4f,18f,9f,18f,accent,1.2f)
    }
    private fun ship(ferry: Boolean) { path {moveTo(p(3f,12f).x,p(3f,12f).y);lineTo(p(21f,12f).x,p(21f,12f).y);lineTo(p(17f,19f).x,p(17f,19f).y);lineTo(p(7f,19f).x,p(7f,19f).y);close()};rect(8f,6f,8f,6f,pale,1f,true);if(ferry) rect(10f,2f,4f,5f,accent.copy(alpha=.35f),1f,true) else {line(12f,6f,12f,2f);path(accent.copy(alpha=.4f)){moveTo(p(12f,2f).x,p(12f,2f).y);lineTo(p(18f,5f).x,p(18f,5f).y);lineTo(p(12f,5f).x,p(12f,5f).y);close()}};repeat(2){i->arc(190f,150f,3f+i*10f,19f,9f,4f,Color(0xFF5CAFD0),1.2f)} }
    private fun car(kind: String) { path {moveTo(p(3f,13f).x,p(3f,13f).y);lineTo(p(6f,8f).x,p(6f,8f).y);lineTo(p(17f,8f).x,p(17f,8f).y);lineTo(p(21f,13f).x,p(21f,13f).y);lineTo(p(20f,18f).x,p(20f,18f).y);lineTo(p(4f,18f).x,p(4f,18f).y);close()};line(7f,9f,6f,13f);line(17f,9f,19f,13f);circle(7f,18f,2f,ink);circle(17f,18f,2f,ink);when(kind){"taxi"->rect(9f,5f,6f,4f,accent.copy(alpha=.4f),1f,true);"ride"->circle(12f,12f,2f,accent.copy(alpha=.45f));"rental"->{circle(18f,5f,3f,Color(0xFFF8FAFC),true);line(16f,5f,21f,5f,accent,1.5f);line(20f,5f,20f,8f)}} }
    private fun bicycle(scooter: Boolean) { circle(6f,17f,4f,Color.Transparent,true);circle(18f,17f,4f,Color.Transparent,true);if(scooter){line(6f,17f,16f,17f,accent,2f);line(16f,17f,14f,5f);line(12f,5f,17f,5f)}else{line(6f,17f,10f,10f,accent,1.5f);line(10f,10f,14f,17f,accent,1.5f);line(14f,17f,6f,17f,accent,1.5f);line(10f,10f,17f,10f);line(17f,10f,18f,17f);line(9f,7f,12f,7f)} }
    private fun building(mark: String, floors: Int) { rect(5f,2f,14f,20f,pale,1f,true);repeat(floors){r->repeat(2){c->rect(8f+c*6f,5f+r*4f,3f,2f,accent.copy(alpha=.38f),.4f)}};rect(10f,17f,4f,5f,ink.copy(alpha=.65f),.5f);text(mark,12f,16f,5f) }
    private fun house(bed: Boolean) { path {moveTo(p(3f,11f).x,p(3f,11f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(21f,11f).x,p(21f,11f).y);lineTo(p(19f,21f).x,p(19f,21f).y);lineTo(p(5f,21f).x,p(5f,21f).y);close()};rect(10f,14f,4f,7f,accent.copy(alpha=.38f),.5f,true);if(bed){line(7f,13f,17f,13f,accent,2f);line(8f,10f,8f,16f)} }
    private fun ticket(star: Boolean) { rect(3f,6f,18f,13f,pale,2f,true);repeat(3){i->circle(3f,8f+i*4f,1.3f,Color(0xFFF8FAFC));circle(21f,8f+i*4f,1.3f,Color(0xFFF8FAFC))};line(9f,7f,9f,18f,accent,1.2f);if(star)text("★",15f,15f,6f)else{line(12f,10f,18f,10f);line(12f,14f,17f,14f)} }
    private fun device(tablet: Boolean) { rect(if(tablet)4f else 7f,2f,if(tablet)16f else 10f,20f,pale,if(tablet)2f else 3f,true);rect(if(tablet)6f else 9f,5f,if(tablet)12f else 6f,13f,accent.copy(alpha=.23f),1f,true);circle(12f,20f,.8f,ink) }
    private fun cross(x: Float, y: Float, size: Float = 4f) { line(x-size,y,x+size,y,accent,2f);line(x,y-size,x,y+size,accent,2f) }
    private fun syringe(needles: Boolean) { scope.rotate(-35f,p(12f,12f)){rect(6f,8f,10f,8f,pale,1f,true);line(16f,12f,22f,12f,ink,if(needles).7f else 1.2f);line(4f,8f,4f,16f,accent,1.8f);line(2f,12f,6f,12f);repeat(3){i->line(8f+i*2f,9f,8f+i*2f,12f,accent,.7f)}} }
    private fun pill() { scope.rotate(-35f,p(12f,12f)){rect(4f,8f,16f,8f,pale,4f,true);rect(4f,8f,8f,8f,accent.copy(alpha=.45f),4f);line(12f,8f,12f,16f)} }
    private fun lungs() { line(12f,3f,12f,10f,accent,1.7f);path {moveTo(p(11f,9f).x,p(11f,9f).y);cubicTo(p(4f,4f).x,p(4f,4f).y,p(2f,20f).x,p(2f,20f).y,p(10f,20f).x,p(10f,20f).y);close()};path {moveTo(p(13f,9f).x,p(13f,9f).y);cubicTo(p(20f,4f).x,p(20f,4f).y,p(22f,20f).x,p(22f,20f).y,p(14f,20f).x,p(14f,20f).y);close()} }
    private fun medicineBottle(mark: String) { rect(6f,7f,12f,14f,pale,2f,true);rect(8f,3f,8f,5f,accent.copy(alpha=.35f),1f,true);text(mark,12f,16f,6f) }
    private fun hands(pressed: Boolean) { path {moveTo(p(3f,14f).x,p(3f,14f).y);lineTo(p(10f,8f).x,p(10f,8f).y);lineTo(p(13f,11f).x,p(13f,11f).y);lineTo(p(8f,18f).x,p(8f,18f).y);close()};path(accent.copy(alpha=.25f)){moveTo(p(21f,10f).x,p(21f,10f).y);lineTo(p(14f,16f).x,p(14f,16f).y);lineTo(p(11f,13f).x,p(11f,13f).y);lineTo(p(16f,6f).x,p(16f,6f).y);close()};if(pressed)circle(12f,12f,2f,accent) }
    private fun dumbbell() { line(5f,12f,19f,12f,ink,2f);repeat(2){i->rect(2f+i*17f,7f,3f,10f,accent.copy(alpha=.4f),1f,true);rect(5f+i*11f,9f,3f,6f,pale,1f,true)} }
    private fun firstAidKit() { rect(3f,7f,18f,14f,pale,3f,true);arc(180f,180f,8f,2f,8f,8f,accent);cross(12f,14f) }
    private fun longTop(belt: Boolean, knit: Boolean = false) { path {moveTo(p(8f,3f).x,p(8f,3f).y);lineTo(p(3f,8f).x,p(3f,8f).y);lineTo(p(6f,12f).x,p(6f,12f).y);lineTo(p(8f,10f).x,p(8f,10f).y);lineTo(p(7f,22f).x,p(7f,22f).y);lineTo(p(17f,22f).x,p(17f,22f).y);lineTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(18f,12f).x,p(18f,12f).y);lineTo(p(21f,8f).x,p(21f,8f).y);lineTo(p(16f,3f).x,p(16f,3f).y);cubicTo(p(14f,7f).x,p(14f,7f).y,p(10f,7f).x,p(10f,7f).y,p(8f,3f).x,p(8f,3f).y);close()};if(belt)line(8f,14f,16f,14f,accent,2f);if(knit)repeat(3){i->line(10f+i*2f,8f,10f+i*2f,20f,accent,.7f)} }
    private fun shortTop(collar: Boolean) { path {moveTo(p(8f,4f).x,p(8f,4f).y);lineTo(p(3f,8f).x,p(3f,8f).y);lineTo(p(6f,13f).x,p(6f,13f).y);lineTo(p(8f,11f).x,p(8f,11f).y);lineTo(p(8f,21f).x,p(8f,21f).y);lineTo(p(16f,21f).x,p(16f,21f).y);lineTo(p(16f,11f).x,p(16f,11f).y);lineTo(p(18f,13f).x,p(18f,13f).y);lineTo(p(21f,8f).x,p(21f,8f).y);lineTo(p(16f,4f).x,p(16f,4f).y);cubicTo(p(14f,8f).x,p(14f,8f).y,p(10f,8f).x,p(10f,8f).y,p(8f,4f).x,p(8f,4f).y);close()};if(collar){line(9f,5f,12f,10f,accent);line(15f,5f,12f,10f,accent);line(12f,10f,12f,20f)} }
    private fun shoe(kind: String) { when(kind){"sandal"->{line(4f,17f,20f,17f,ink,2f);arc(180f,180f,7f,7f,10f,10f,accent,2f);line(8f,12f,16f,12f)};"slipper"->{path {moveTo(p(4f,17f).x,p(4f,17f).y);cubicTo(p(10f,5f).x,p(10f,5f).y,p(19f,9f).x,p(19f,9f).y,p(21f,17f).x,p(21f,17f).y);close()};line(8f,12f,17f,16f,accent,2f)};else->{path {moveTo(p(3f,13f).x,p(3f,13f).y);lineTo(p(10f,5f).x,p(10f,5f).y);cubicTo(p(12f,13f).x,p(12f,13f).y,p(21f,12f).x,p(21f,12f).y,p(21f,18f).x,p(21f,18f).y);lineTo(p(3f,18f).x,p(3f,18f).y);close()};if(kind=="sneaker")repeat(3){i->line(9f+i*2f,10f,12f+i*2f,12f,accent)}else line(8f,14f,18f,14f,accent)}} }
    private fun bottleShape() { rect(7f,7f,10f,14f,pale,2f,true);rect(9f,3f,6f,5f,accent.copy(alpha=.35f),1f,true);line(9f,12f,15f,12f,accent) }
    private fun squareSymbol(mark: String, textSize: Float = 7f) { rect(3f,3f,18f,18f,accent.copy(alpha=.14f),2f,true);text(mark,12f,15f,textSize) }
    private fun animalMeat(kind: String) { val body=when(kind){"pork"->Color(0xFFF0A3A3);"beef"->Color(0xFFB96A5D);else->Color(0xFFD5B18A)};circle(12f,12f,8f,body);when(kind){"pork"->{circle(8f,5f,2f,body);circle(16f,5f,2f,body);circle(12f,14f,3f,Color(0xFFF7C5C5));circle(11f,14f,.6f,ink);circle(13f,14f,.6f,ink)};"beef"->{arc(180f,150f,3f,1f,8f,8f,ink,1.5f);arc(210f,150f,13f,1f,8f,8f,ink,1.5f);circle(12f,15f,2f,Color(0xFFE1A497))};else->{arc(190f,160f,2f,1f,8f,10f,ink,1.7f);arc(190f,160f,14f,1f,8f,10f,ink,1.7f);circle(12f,15f,2f,Color(0xFFE8CDB0))}} }
    private fun steak(color: Color, bone: Boolean) { path(color){moveTo(p(5f,7f).x,p(5f,7f).y);cubicTo(p(11f,2f).x,p(11f,2f).y,p(21f,6f).x,p(21f,6f).y,p(20f,13f).x,p(20f,13f).y);cubicTo(p(18f,22f).x,p(18f,22f).y,p(3f,21f).x,p(3f,21f).y,p(5f,7f).x,p(5f,7f).y);close()};if(bone){line(16f,15f,21f,20f,Color(0xFFFFE8D2),3f);circle(21f,20f,2f,Color(0xFFFFE8D2),true)}else{arc(210f,210f,8f,7f,8f,8f,Color(0xFFFFD4C5),2f)} }
}
