package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.multiExpenseItemOf

@Composable
internal fun MultiLevelMarkerIcon(value: String, modifier: Modifier = Modifier) {
    val item = multiExpenseItemOf(value)
    if (item != null) {
        MultiLevelLeafIcon(item, modifier)
        return
    }
    val groupId = multiExpenseGroupIdOfCategory(value) ?: value.removePrefix("group:")
    MultiLevelGroupIcon(groupId, modifier)
}

/** Flat first-level drawings whose silhouette identifies the category. */
@Composable
private fun MultiLevelGroupIcon(groupId: String, modifier: Modifier) {
    val kind = multiExpenseGroupOf(groupId)?.iconKind ?: "misc"
    val accent = groupAccent(groupId)
    val ink = Color(0xFF3E4A55)
    val pale = accent.copy(alpha=.16f)
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val ox = (size.width-size.minDimension)/2f
        val oy = (size.height-size.minDimension)/2f
        fun p(x:Float,y:Float)=Offset(ox+x*u,oy+y*u)
        fun s(w:Float,h:Float)=Size(w*u,h*u)
        fun line(x1:Float,y1:Float,x2:Float,y2:Float,c:Color=ink,w:Float=1.4f)=drawLine(c,p(x1,y1),p(x2,y2),w*u,StrokeCap.Round)
        fun circle(x:Float,y:Float,r:Float,c:Color=accent,stroke:Boolean=false)=drawCircle(c,r*u,p(x,y),style=if(stroke)Stroke(1.3f*u)else Fill)
        fun rect(x:Float,y:Float,w:Float,h:Float,c:Color=pale,r:Float=1.6f,stroke:Boolean=false)=drawRoundRect(c,p(x,y),s(w,h),CornerRadius(r*u),style=if(stroke)Stroke(1.3f*u)else Fill)
        fun arc(start:Float,sweep:Float,x:Float,y:Float,w:Float,h:Float,c:Color=ink,sw:Float=1.35f)=drawArc(c,start,sweep,false,p(x,y),s(w,h),style=Stroke(sw*u,cap=StrokeCap.Round))
        fun house() {
            val roof=Path().apply{moveTo(p(4f,11f).x,p(4f,11f).y);lineTo(p(12f,4f).x,p(12f,4f).y);lineTo(p(20f,11f).x,p(20f,11f).y)}
            drawPath(roof,ink,style=Stroke(1.5f*u,cap=StrokeCap.Round));rect(6f,10f,12f,10f,pale,1.3f,true);rect(10.4f,14f,3.2f,6f,accent.copy(alpha=.72f),.5f)
        }
        drawCircle(pale,10.5f*u,p(12f,12f))
        when(kind){
            "meal"->{arc(0f,180f,4f,8f,16f,11f,accent);line(5f,13.5f,19f,13.5f);line(8f,5f,16f,5f,accent);line(9f,8f,8f,5f);line(14f,8f,13f,5f)}
            "drink"->{val q=Path().apply{moveTo(p(7f,7f).x,p(7f,7f).y);lineTo(p(17f,7f).x,p(17f,7f).y);lineTo(p(15.5f,20f).x,p(15.5f,20f).y);lineTo(p(8.5f,20f).x,p(8.5f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.35f*u));line(14f,8f,17f,3.5f,accent);circle(10f,12f,1f);circle(14f,15f,.8f)}
            "cart"->{line(4f,5f,6f,5f);line(6f,5f,8f,15f);line(8f,15f,18f,15f);val q=Path().apply{moveTo(p(7f,7f).x,p(7f,7f).y);lineTo(p(20f,7f).x,p(20f,7f).y);lineTo(p(18f,13f).x,p(18f,13f).y);lineTo(p(8f,13f).x,p(8f,13f).y);close()};drawPath(q,accent.copy(alpha=.28f));drawPath(q,ink,style=Stroke(1.3f*u));circle(10f,18.5f,1.2f);circle(17f,18.5f,1.2f)}
            "fresh"->{line(12f,7f,12f,19f,accent);line(7f,12f,17f,12f,accent);val q=Path().apply{moveTo(p(12f,8f).x,p(12f,8f).y);cubicTo(p(5f,8f).x,p(5f,8f).y,p(4f,3f).x,p(4f,3f).y,p(12f,4f).x,p(12f,4f).y);cubicTo(p(20f,3f).x,p(20f,3f).y,p(19f,8f).x,p(19f,8f).y,p(12f,8f).x,p(12f,8f).y)};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1.3f*u));arc(0f,180f,5f,10f,14f,10f)}
            "home","housing"->house()
            "appliance"->{rect(6f,3.5f,12f,17f,pale,2f,true);line(6f,10f,18f,10f,accent);circle(15f,7f,.8f);line(9f,12.5f,9f,17.5f);line(15f,12.5f,15f,17.5f)}
            "fashion"->{val q=Path().apply{moveTo(p(8f,5f).x,p(8f,5f).y);lineTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(7f,12f).x,p(7f,12f).y);lineTo(p(8f,10f).x,p(8f,10f).y);lineTo(p(8f,20f).x,p(8f,20f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(16f,10f).x,p(16f,10f).y);lineTo(p(17f,12f).x,p(17f,12f).y);lineTo(p(20f,8f).x,p(20f,8f).y);lineTo(p(16f,5f).x,p(16f,5f).y);cubicTo(p(15f,8f).x,p(15f,8f).y,p(9f,8f).x,p(9f,8f).y,p(8f,5f).x,p(8f,5f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.3f*u));line(10f,11f,14f,11f,accent)}
            "travel"->{rect(4f,9f,16f,7f,pale,2f,true);circle(8f,18f,1.5f);circle(17f,18f,1.5f);line(7f,9f,9f,5f);line(9f,5f,15f,5f);line(15f,5f,17f,9f);line(8f,12f,16f,12f,accent)}
            "digital"->{rect(7f,3f,10f,18f,pale,2.2f,true);line(9f,6f,15f,6f,accent);circle(12f,18f,.8f);line(19f,8f,21f,6f,accent);line(19f,12f,22f,9f,accent)}
            "health"->{
                rect(4f,8f,16f,12f,pale,2.4f,true)
                rect(8.5f,4f,7f,5f,Color.Transparent,1.4f,true)
                rect(10.4f,10f,3.2f,8f,accent,.7f)
                rect(8f,12.4f,8f,3.2f,accent,.7f)
            }
            "gift"->{rect(5f,9f,14f,11f,pale,1.5f,true);rect(4f,7f,16f,4f,accent.copy(alpha=.3f),1f,true);line(12f,7f,12f,20f,accent);arc(180f,180f,6f,3f,6f,6f,accent);arc(180f,180f,12f,3f,6f,6f,accent)}
            "fun"->{rect(4f,8f,16f,9f,pale,4f,true);line(7f,12.5f,11f,12.5f);line(9f,10.5f,9f,14.5f);circle(15f,11f,1f);circle(17.5f,14f,1f)}
            "study"->{rect(4f,5f,8f,15f,pale,1f,true);rect(12f,5f,8f,15f,accent.copy(alpha=.15f),1f,true);line(12f,6f,12f,20f,accent);line(6f,9f,10f,9f);line(14f,9f,18f,9f)}
            "pet"->{circle(12f,14f,4.2f,pale,true);circle(7f,8f,2f,accent.copy(alpha=.55f));circle(11f,6.5f,2f,accent.copy(alpha=.55f));circle(15f,6.8f,2f,accent.copy(alpha=.55f));circle(18f,9f,1.9f,accent.copy(alpha=.55f))}
            "finance"->{circle(12f,12f,7f,pale,true);line(12f,6f,12f,18f,accent);arc(90f,180f,8.5f,7.5f,7f,5f);arc(270f,180f,8.5f,11.5f,7f,5f)}
            "subscription"->{rect(5f,6f,14f,12f,pale,2f,true);circle(9f,12f,1.2f);circle(15f,12f,1.2f);line(8f,4f,10f,6f);line(16f,4f,14f,6f)}
            "misc"->{
                line(12f,12f,12f,21f,Color(0xFF55916A),1.5f)
                arc(210f,130f,6f,14f,7f,5f,Color(0xFF55916A),1.5f)
                arc(200f,130f,11f,16f,7f,5f,Color(0xFF55916A),1.5f)
                repeat(6){i->
                    val angle=Math.toRadians((i*60.0)-90.0)
                    circle(12f+(kotlin.math.cos(angle)*4.2).toFloat(),10f+(kotlin.math.sin(angle)*4.2).toFloat(),2.6f,accent.copy(alpha=.38f),true)
                }
                circle(12f,10f,2.1f,Color(0xFFF2B84B))
            }
            else->{circle(12f,12f,6f,pale,true);line(12f,7f,12f,17f,accent);line(7f,12f,17f,12f,accent)}
        }
    }
}

private fun groupAccent(groupId:String)=when(groupId){
    "meals"->Color(0xFFE36A4A);"drinks"->Color(0xFFB45A9B);"groceries"->Color(0xFF487CC8);"fresh"->Color(0xFF4B9A68);"home_daily"->Color(0xFF5C8D92);"appliances"->Color(0xFF596B8D);"fashion"->Color(0xFFC0567D);"travel"->Color(0xFFCA7A35);"digital"->Color(0xFF5368C6);"health"->Color(0xFFD75B64);"housing"->Color(0xFF8B6B50);"social"->Color(0xFFD14F72);"entertainment"->Color(0xFF7854B8);"study"->Color(0xFF3F76A8);"pets"->Color(0xFFB47A42);"finance"->Color(0xFFB08B2E);"subscriptions"->Color(0xFF5277A5);else->Color(0xFF777088)
}
