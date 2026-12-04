package icu.freefeng.singleentry.data

import androidx.compose.runtime.mutableStateListOf

data class CatalogPlace(val name: String, val kind: PlaceKind, val keywords: String = "")

object PlaceCatalog {
    /** Well-known bakery, cake and Chinese pastry shops shown in Discover. */
    private val bakeryNames = """
        好利来,元祖食品,幸福西饼,美心西饼,鲍师傅,仟吉,巴黎贝甜,味多美,米旗,泸溪河,超港,
        詹记桃酥,21Cake,诺心LECAKE,面包新语,多乐之日,爸爸糖手工吐司,KUMO KUMO,
        85度C,克莉丝汀,桃李面包,稻香村,罗森尼娜,皇冠蛋糕,米兰西饼,可莎蜜儿,
        红跑车,浮力森林,原麦山丘,沁园蛋糕,爱达乐,宫廷桃酥王,墨茉点心局,
        虎头局渣打饼行,祥禾饽饽铺,广莲申,宜芝多,红宝石蛋糕,静安面包房,
        Baker & Spice,The Cheesecake Factory,茉莉点心局,青桔烘焙,木鱼烘焙
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    /** Frequently searched barbecue and hot-pot brands, including Fuyang picks. */
    private val featuredGrillAndHotpotNames = """
        流浪泡泡烤肉,蚂蚁洞烤肉,水浒烤肉,炭窑水浒烤肉,寻江禾烤肉,大口吃肉,大口吃肉烤肉,韩宫宴,半肥瘦烤肉,
        木屋烧烤,丰茂烤串,九田家烤肉,九田家黑牛烤肉,新石器烤肉,西塔老太太,酒拾烤肉,很久以前羊肉串,
        牛角烧肉,汉拿山,权金城,姜虎东白丁,赤坂亭,肉祭烧肉,肉祭烧肉一番,韩时烤肉,本家韩国料理,
        焙请烤肉铺子,酒肉门烤肉,猫抓烤肉,破店肥哈,牧羊村烤肉,何师烧烤,冰城串吧,聚点串吧,
        海底捞,小龙坎,小龙坎老火锅,谭鸭血,谭鸭血老火锅,楠火锅,朱光玉火锅馆,德庄火锅,刘一手火锅,
        蜀大侠,珮姐老火锅,佩姐老火锅,大龙燚,季季红火锅,傣妹火锅,小肥羊,呷哺呷哺,巴奴毛肚火锅,
        湊湊火锅,捞王锅物料理,七欣天,哥老官,左庭右院,重庆高老九,许府牛,许府牛杂,广顺兴,
        怂火锅,贤合庄,电台巷火锅,马路边边串串,袁记串串香,屋头串串香,钢管厂五区小郡肝,
        大斌家串串火锅,签王之王,朝天门火锅,桥头火锅,秦妈火锅,重庆小天鹅,蜀九香,麻辣空间,
        东来顺,潮正和牛肉火锅,八合里牛肉火锅,左庭右院鲜牛肉火锅,小辉哥火锅
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val restaurantNames = """
        海底捞,呷哺呷哺,小龙坎,蜀大侠,大龙燚,谭鸭血,楠火锅,珮姐老火锅,德庄火锅,刘一手火锅,重庆刘一手,巴奴毛肚火锅,湊湊火锅,哥老官,左庭右院,七欣天,捞王锅物料理,贤合庄,朱光玉火锅馆,怂火锅,九毛九,太二酸菜鱼,江渔儿,有家酸菜鱼,姚姚酸菜鱼,探鱼,炉鱼,半天妖烤鱼,鱼酷,新石器烤肉,木屋烧烤,很久以前羊肉串,丰茂烤串,西塔老太太,酒拾烤肉,汉拿山,权金城,韩宫宴,牛角烧肉,赤坂亭,姜虎东白丁,肉祭烧肉,小菜园,外婆家,绿茶餐厅,新白鹿餐厅,南京大牌档,桂满陇,西贝莜面村,云海肴,费大厨辣椒炒肉,农耕记,兰湘子,炊烟小炒黄牛肉,湘阁里辣,望湘园,巡湘记,辛香汇,眉州东坡,陶陶居,广州酒家,点都德,避风塘,唐宫,利苑,蔡澜港式点心,添好运,翠华餐厅,太兴餐厅,大家乐,真功夫,永和大王,老乡鸡,乡村基,大米先生,南城香,和府捞面,遇见小面,陈香贵,马记永,张拉拉,李先生牛肉面,兰州拉面,东方宫,味千拉面,丸龟制面,康师傅私房牛肉面,五爷拌面,霸蛮湖南米粉,蒙自源,阿香米线,杨国福麻辣烫,张亮麻辣烫,觅姐麻辣烫,麻辣盛艳,吉野家,食其家,松屋,萨莉亚,必胜客,达美乐披萨,棒约翰,尊宝比萨,乐凯撒披萨,比格比萨,麦当劳,肯德基,汉堡王,德克士,华莱士,塔斯汀中国汉堡,派乐汉堡,贝克汉堡,卡乐星,Shake Shack,Five Guys,赛百味,瑞幸咖啡,星巴克,库迪咖啡,Manner Coffee,M Stand,Seesaw Coffee,太平洋咖啡,上岛咖啡,挪瓦咖啡,肯悦咖啡,幸运咖,本来不该有,茶颜悦色,霸王茶姬,喜茶,奈雪的茶,蜜雪冰城,古茗,茶百道,沪上阿姨,书亦烧仙草,一点点,CoCo都可,益禾堂,甜啦啦,快乐柠檬,贡茶,悸动烧仙草,七分甜,乐乐茶,爷爷不泡茶,茉莉奶白,柠季,林里手打柠檬茶,阿水大杯茶,冰雪时光,85度C,好利来,鲍师傅,泸溪河,桃李面包,面包新语,巴黎贝甜,元祖食品,克莉丝汀,味多美,仟吉,米旗,稻香村,詹记桃酥,达利园,满记甜品,鲜芋仙,许留山,DQ冰雪皇后,哈根达斯,钟薛高,罗森饭团,全家便当,便利蜂,紫燕百味鸡,绝味鸭脖,周黑鸭,煌上煌,廖记棒棒鸡,留夫鸭,正新鸡排,继光香香鸡,无穷烤鸡,叫了个炸鸡,夸父炸串,盛香亭,喜家德水饺,袁记云饺,船歌鱼水饺,大娘水饺,熊大爷现包饺子,老盛昌汤包,巴比馒头,庆丰包子铺,狗不理,小杨生煎,阿甘锅盔,曼玲粥店,三米粥铺,宏状元,嘉和一品,老娘舅,米村拌饭,谷田稻香,鱼你在一起,魏家凉皮,凉皮先生,犟骨头,超意兴,张亮麻辣烫,一鸣真鲜奶吧,廖记,胖哥俩肉蟹煲,蛙来哒,蛙小侠,虾吃虾涮,黄记煌,焖锅部落,王品牛排,豪客来,豪享来,西堤牛排,赤坂亭,蓝蛙,新元素,简餐,食堂,学校食堂,公司食堂,医院食堂,社区食堂,
        小肥羊,东来顺,海银海记,季季红火锅,傣妹火锅,重庆小天鹅,秦妈火锅,桥头火锅,蜀九香,麻辣空间,大斌家串串火锅,钢管厂五区小郡肝,马路边边串串,付小姐在成都,签王之王,袁老四火锅,电台巷火锅,朝天门火锅,小郡肝串串香,宽窄巷子火锅,围炉锅盔,潮正和牛肉火锅,八合里牛肉火锅,左庭右院鲜牛肉火锅,许府牛杂,小龙坎老火锅,小辉哥火锅,楼兰新疆主题餐厅,耶里夏丽,巴依老爷,很久以前只是家串店,冰城串吧,管氏翅吧,何师烧烤,聚点串吧,木屋烧烤工场,九田家黑牛烤肉,酒肉门烤肉,米村拌饭馆,本家韩国料理,韩时烤肉,首尔大排档,泰香米,蕉叶餐厅,泰妃殿,暹罗泰,萨瓦迪卡,星怡会,莆田餐厅,海门鱼仔,悦榕庄中餐厅,徐记海鲜,顺峰海鲜酒家,海鲜时间,钱小奴海鲜自助,第六季自助餐厅,汉巴味德,好伦哥,金钱豹,四海一家,千岛湖蒸汽鱼,旺顺阁鱼头泡饼,江边城外,烤匠麻辣烤鱼,令狐冲烤鱼,愿者上钩,蜀江烤鱼,四季民福,大董烤鸭店,便宜坊,全聚德,花家怡园,局气,小吊梨汤,金百万,紫光园,护国寺小吃,田老师红烧肉,眉州小吃,丰收日,顺风大酒店,上海小南国,新旺茶餐厅,老吉士上海菜,弄堂里,杭州酒家,张生记,知味观,咬不得高祖生煎,同庆楼,徽商故里,徽宴楼,文和友,玉楼东,冰火楼,彭厨,厨嫂当家,毛家饭店,赣菜新概念,醉得意,老福洲,八闽小聚,闽南荟,蔡澜越南粉,越小品,阿瓦山寨,彭德楷黄焖鸡,杨铭宇黄焖鸡米饭,张秀梅烤肉拌饭,老街称盘麻辣烫,小谷姐姐麻辣拌,老盛兴汤包馆,五芳斋,真圆粢饭团,谷连天八宝粥,粥员外,粥饼故事,煎饼道,杂粮煎饼,煎饼记,熊家韩式炸鸡,正谈炸鸡,临榆炸鸡腿,虎头炸,塔可钟,快乐蜂,华莱士全鸡汉堡,超级鸡车,炸鸡叔叔,壹只蟹蟹煲饭,煲仔皇,仔皇煲,小女当家,悟饭,真蒸味,蒸小皖,荷叶炒饭,犇腾牛排,米斯特比萨,站点披萨,速度披萨,玛格利塔披萨,达美乐,必胜客宅急送,Wagas沃歌斯,Baker & Spice,The Cheesecake Factory,乐意坊,意浓世界,元气寿司,争鲜回转寿司,寿司郎,滨寿司,藏寿司,将太无二,上井精致料理,大渔铁板烧,一绪寿喜烧,铃木食堂,鸟屯,鸟泽,博多一幸舍,一风堂拉面,赤熊拉面,摩打食堂,池奈日式咖喱蛋包饭,Tims天好咖啡,COSTA咖啡,皮爷咖啡,Blue Bottle蓝瓶咖啡,Arabica咖啡,麦隆咖啡,代数学家咖啡,不眠海,歪咖啡,猫屎咖啡,雕刻时光咖啡,漫咖啡,猫空咖啡,茶话弄,茶理宜世,茶救星球,丘大叔柠檬茶,柠檬向右,煲珠公,吾饮良品,新时沏,小眷村,鹿角巷,黑泷堂,厝内小眷村,SEVENBUS,伏见桃山,KOI Thé,快乐番薯,阿嬷手作,马伍旺饮料厂,茶主张,罗森尼娜,皇冠蛋糕,幸福西饼,21Cake,诺心LECAKE,米兰西饼,可莎蜜儿,红跑车,浮力森林,原麦山丘,多乐之日,沁园蛋糕,爱达乐,宫廷桃酥王,爸爸糖手工吐司,墨茉点心局,虎头局渣打饼行,酥小糖,乔治队长,泽田本家,祥禾饽饽铺,广莲申,南洋大师傅,马迭尔冷饮,吴裕泰冰淇淋,野人先生,波比艾斯,爱茜茜里,碰碰凉,蜜雪皇后,DQ,宜芝多,红宝石蛋糕,哈尔滨食品厂,静安面包房,清真食堂,兰州牛肉面,沙县小吃,福建千里香馄饨,黄焖鸡米饭,桂林米粉,柳州螺蛳粉,重庆小面,云南过桥米线,淮南牛肉汤,南京鸭血粉丝汤,潮汕牛肉丸,隆江猪脚饭,烧腊店,港式茶餐厅
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val teaDrinkNames = """
        瑞幸咖啡,星巴克,库迪咖啡,Manner Coffee,M Stand,Seesaw Coffee,太平洋咖啡,上岛咖啡,挪瓦咖啡,肯悦咖啡,幸运咖,本来不该有,茶颜悦色,霸王茶姬,喜茶,奈雪的茶,蜜雪冰城,古茗,茶百道,沪上阿姨,书亦烧仙草,一点点,CoCo都可,益禾堂,甜啦啦,快乐柠檬,贡茶,悸动烧仙草,七分甜,乐乐茶,爷爷不泡茶,茉莉奶白,柠季,林里手打柠檬茶,LINLEE林里,阿水大杯茶,冰雪时光,一鸣真鲜奶吧,Tims天好咖啡,COSTA咖啡,皮爷咖啡,Blue Bottle蓝瓶咖啡,Arabica咖啡,麦隆咖啡,代数学家咖啡,不眠海,歪咖啡,猫屎咖啡,雕刻时光咖啡,漫咖啡,猫空咖啡,茶话弄,茶理宜世,茶救星球,丘大叔柠檬茶,柠檬向右,煲珠公,吾饮良品,新时沏,小眷村,鹿角巷,黑泷堂,厝内小眷村,SEVENBUS,伏见桃山,KOI Thé,快乐番薯,阿嬷手作,马伍旺饮料厂,茶主张,
        卡旺卡,百分茶,桂桂茶,茉沏,茉莉奶绿,爷爷的茶,茶小开,茶小季,茶小满,茶小仙,茶理一世,茶百道鲜果茶,古茗茶饮,沪上阿姨鲜果茶,霸王茶姬原叶鲜奶茶,奈雪的茶PRO,喜茶GO,蜜雪冰城鲜果茶,幸运咖现磨咖啡,瑞幸轻乳茶,库迪现磨咖啡,挪瓦NOWWA咖啡,本宫的茶,皇茶,御可贡茶,大卡司,鲜果时间,地下铁奶茶,港饮之港,避风塘奶茶,都可茶饮,茶桔便,街吧奶茶,舞茶道,哈姆特,地下铁,奶熊奶茶,巡茶,茶物语,茶风暴,茶之都,茶香香,茶巢,茶先森,茶小白,柠檬工坊,柠檬共和国,柠檬有约,柠檬达人,果呀呀,果麦,果子熟了,果然鲜,果缤纷茶饮,榴芒一刻,鲜榨果汁店,椰不二,椰小鸡茶饮,椿风养生茶饮,荷田水铺,煮叶,茶煮,煮茶先森,霸王茶铺,桃园三章,初茶,眷茶,拾光茶饮,森茶,寻茶,小茶堂,小茶日记,茶屿,茶托邦,茶主张原叶茶,茶颜山,茶颜观色,茶颜时光,茶百戏,茶博士,茶公子,茶小姐,茶与布朗,茶里,茶人岭,茶马古道茶馆,吴裕泰茶庄,张一元茶庄,天福茗茶,八马茶业,华祥苑茗茶,小罐茶体验店,
        茉酸奶,Blueglass酸奶,兰熊鲜奶,酸奶罐罐,王子拉茶,老挝冰咖啡,泰绿柠檬茶,手打柠檬茶,手作酸奶,鲜奶吧,果茶店,奶茶店,咖啡馆,独立咖啡店,Lavazza拉瓦萨,illy咖啡,Peet's Coffee,Grid Coffee,Gee Coffee,鹰集咖啡,永璞咖啡,三顿半咖啡,时萃咖啡,隅田川咖啡,连咖啡,质馆咖啡,少数派咖啡,鱼眼咖啡,明谦咖啡,Metal Hands,OPS咖啡,SeeSaw咖啡,Manner咖啡,MStand咖啡,Tim Hortons,Pacific Coffee,Coffee Box,McCafé麦咖啡,肯德基K咖啡,星巴克臻选,瑞幸咖啡快取店,库迪咖啡快取店,阜阳本地奶茶店,阜阳本地咖啡馆
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val fuyangRestaurantNames = """
        田三卷馍,胡同口馄饨,胡同口餐厅,胡同口社区店,小有滋味餐厅,小谭刀削面,老地方撒汤,王小花家吃货食堂,王小花卷馍,皖小阜热干面,晥小阜,三味咸馍,一碗格拉条,闫家粉鸡,插花高玉宝牛肉汤,阜阳名小吃旗舰店,王老太粉鸡,紫琳豆杂面条,莲池格拉条,凤英粉鸡,苏记格拉条,老五地锅咸馍店,秦老九粉鸡店,太板一号,颍上县丽水渔村,阜南县杏花村大酒店,春峰驴肉汤馆,临泉县喜庆农家院,东风湖生态园,大戏院卷馍,千百意老张卷馍,大隅首梁氏卷馍,卷馍工坊,晥小妮卷馍,吉祥卷馍,董记卷馍,盼哥卷馍,颍东插花粉子馍,颍上江口面筋卷馍,洪胡子枕头馍,蚕丝大馍,东关韩虎枕头馍,李家枕头馍,韩六枕头馍,穆老头枕头馍,白家千层枕头馍,界首老闪杆子馍,东关鏊子馍,阜阳名小吃鏊子馍,东关清真小吃街,东关牛肉汤,东关羊肉汤,东关粉汤鸡,东关油香,插花牛肉汤,插花牛肉板面,阜阳格拉条,颍州格拉条,颍泉格拉条,颍东格拉条,阜阳卷馍,颍州卷馍,阜阳粉鸡,阜阳撒汤,阜阳咸馍,阜阳枕头馍,阜阳鏊子馍,阜阳蒸面条,阜阳豆杂面,阜阳鸡蛋茶,阜阳羊肉汤,阜阳牛肉汤,阜阳麻糊汤,阜阳油茶,阜阳辣汤,阜阳粉汤,阜阳烧饼,阜阳油酥烧饼,阜阳锅盔,阜阳水烙馍,阜阳地锅鸡,阜阳地锅咸馍,阜阳馓子,阜阳糖糕,阜阳油角,阜阳麻叶,阜阳酱豆,太和板面,太和羊肉板面,太和粉鸡,太和樱桃,太和贡椿,太和桔梗,太和羊肉汤,临泉迎仙板鸡,临泉布袋馍,临泉芥菜,临泉蒸肉,阜南方集卤肉,阜南方集馓子,阜南郜台板鸭,阜南曹集蚬子,颍上八里河鱼宴,颍上江店孜面筋,颍上管仲酒家,界首五香牛肉,界首驴肉汤,界首壮馍,界首茶干,插花高家牛肉汤,插花李记牛肉汤,闻集羊肉汤,行流羊肉汤,伍明羊肉汤,口孜清真牛肉汤,杨楼孜粉鸡,老庙牛肉汤,正午粉鸡,冉庙粉鸡,袁寨粉鸡,程集羊肉汤,九龙羊肉汤,王店牛肉汤,三塔羊肉汤,阜阳老街小吃,双清湾夜市,颍州万达美食,吾悦广场美食,商厦时代广场美食,宝龙广场美食,阜阳生态园农家菜,阜阳农家地锅,颍淮人家,颍州人家,淮河人家,皖北人家,阜阳宴,颍州宴,泉河人家,沙颍人家
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val fuyangSupermarketNames = """
        阜阳商厦中新超市,阜阳商厦中新卖场,阜阳商厦中新超市十五中店,阜阳商厦中新商城临泉卖场,阜阳华联超市,阜阳大润发,阜阳永辉超市,阜阳万家福超市,阜阳万达永辉,阜阳吾悦永辉,阜阳世纪联华,阜阳苏果超市,阜阳华润万家,阜阳沃尔玛,阜阳盒马鲜生,阜阳邻几便利店,阜阳美宜佳,阜阳便利蜂,阜阳好邻居超市,颍州万家福超市,颍泉生活超市,颍东生活超市,临泉中新超市,太和华联超市,阜南华联超市,颍上华联超市,界首生活超市,阜阳农贸市场,瑶海农产品市场,阜阳临沂商城,颍州菜市场,颍泉菜市场,颍东菜市场,阜阳商厦,阜阳时代广场超市
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val supermarketNames = """
        大润发超市,大润发,欧尚超市,沃尔玛,山姆会员商店,家乐福,永辉超市,永辉生活,盒马鲜生,盒马NB,麦德龙,开市客Costco,华润万家,Ole精品超市,blt精品超市,苏果超市,世纪联华,联华超市,华联超市,北京华联,BHG精品超市,物美超市,多点DMALL,美廉美,超市发,京客隆,首航超市,天虹超市,步步高超市,家家悦,利群超市,中百仓储,中百超市,武商超市,红旗连锁,舞东风,人人乐,卜蜂莲花,佳乐家,新一佳,三江购物,新华都,冠超市,胖东来,丹尼斯超市,万德隆,百佳永辉,百佳超市,CitySuper,city'super,伊藤洋华堂,久光超市,阪急超市,罗森,全家便利店,7-ELEVEN,便利蜂,美宜佳,天福便利店,红旗便利,十足便利店,可的便利店,好德便利店,喜士多,苏宁小店,京东便利店,昆仑好客,易捷便利店,Today便利店,见福便利店,唐久便利,金虎便利,快客便利,邻几便利店,芙蓉兴盛,兴盛优选,钱大妈,谊品生鲜,生鲜传奇,朴朴超市,叮咚买菜,小象超市,美团买菜,淘菜菜,多多买菜,天猫超市,京东超市,一号店,百果园,鲜丰水果,果多美,绿叶水果,好想来零食,赵一鸣零食,零食很忙,老婆大人,来伊份,良品铺子,三只松鼠,零食有鸣,戴永红量贩零食,万辰零食,锅圈食汇,清美鲜食,光明随心订,正大优鲜,本来生活,都市丽人生活超市,社区生鲜店,农贸市场,菜市场,校园超市,社区超市,进口商品超市,母婴超市,屈臣氏,万宁,无印良品,名创优品,宜家食品超市,迪卡侬,宜得利,山姆,奥乐齐ALDI,ALDI奥乐齐,山姆极速达,
        永旺超市,AEON永旺,美思佰乐,SPAR超市,嘉荣SPAR,乐购超市,易初莲花,大商新玛特,大商超市,比优特超市,地利生鲜,新天地超市,农工商超市,城市超市,捷强超市,良友超市,华冠超市,信誉楼超市,北国超市,惠友超市,家兴超市,美特好超市,山西华联,利客来超市,维客超市,银座超市,统一银座,中商平价,雅斯超市,中百生活剧场,友阿超市,佳惠超市,新佳宜超市,通程万惠,重百超市,新世纪超市,合力超市,惠民生鲜,西亚超市,西亚兴安,雅家乐超市,胜佳超市,鲜风生活,小象生鲜,七鲜超市,京东七鲜,彩食鲜,超级物种,永辉Bravo,华润苏果,苏果好的,苏果便利,华润万家Vango,万家MART,万家CITY,Olé超市,Blt超市,Bravo精品超市,绿地优选,G-Super绿地优选,APITA超市,LOTUS莲花超市,M会员商店,Fudi会员商店,尧舜牡丹超市,凯虹生活超市,世纪华联,华联生活超市,惠万家超市,乐尔乐超市,好又多超市,家润多超市,旺中旺超市,新合作超市,供销社超市,爱家超市,三毛超市,万客隆超市,乐家超市,亿客隆超市,发到家超市,新百连超市,金好来超市,金客隆超市,百信超市,亿佳超市,万福超市,万佳超市,佳家超市,家家乐超市,惠生活超市,鲜生活超市,悦活里超市,U购超市,天惠超市,好邻居超市,每一天便利店,全时便利店,OK便利店,C-Store喜士多,良友便利店,之上便利店,有家便利店,友客便利店,36524便利店,国大365便利店,WOWO便利店,天虹微喔,珊珊便利店,可多便利店,易站便利店,百里臣便利店,美佳宜便利店,倍全便利店,易捷,罗森LAWSON,全家FamilyMart,柒一拾壹便利店,711便利店,十足,快客,可的,好德,红旗连锁便利店,舞东风便利店,邻几,见福,唐久,金虎,昆仑好客便利店,京东便利,苏宁小店便利店,小米之家,苹果直营店,华为体验店,永辉mini,盒马mini,盒马奥莱,盒马邻里,山姆云家,多点超市,饿了么买菜,美团优选,橙心优选,十荟团,兴盛社区团购,淘鲜达,百联到家,每日优鲜,食行生鲜,菜划算,美菜商城,莲菜网,1919酒类直供,华致酒行,酒便利,名品世家,中粮名庄荟,零食优选,零食舱,糖巢零食,爱零食,座上客零食,零食工坊,零食码头,悠百佳,怡佳仁,一扫光零食,贪吃小站,薛记炒货,百草味,座上客,果缤纷,果唯伊,水果营行,洪九果品,叶氏兄弟水果,切果NOW,花果山水果,每日鲜果,家辉生鲜,吉选超市,大张超市,王府井超市,安德利超市,三和超市,华联吉买盛,百联RISO,第一食品商店,正广和网上超市,光明便利屋,优鲜工坊,菜丁市场,生鲜码头,农夫市集,社区菜店,粮油店,副食品店
    """.trimIndent().replace("\n", "").split(',').map(String::trim).filter(String::isNotBlank)

    private val teaDrinkKeys = teaDrinkNames.map { it.lowercase() }.toSet()
    private val bakeryKeys = bakeryNames.map { it.lowercase() }.toSet()

    private val builtInEntries: List<CatalogPlace> = (
        featuredGrillAndHotpotNames.map { CatalogPlace(it, PlaceKind.RESTAURANT, "烤肉 烧烤 火锅 串串") } +
        restaurantNames.distinct().filterNot { it.lowercase() in teaDrinkKeys || it.lowercase() in bakeryKeys }
            .map { CatalogPlace(it, PlaceKind.RESTAURANT) } +
            fuyangRestaurantNames.distinct().map { CatalogPlace(it, PlaceKind.RESTAURANT, "阜阳 颍州 颍泉 颍东 本地美食") } +
            teaDrinkNames.distinct().map { CatalogPlace(it, PlaceKind.TEA_DRINK, if (it.startsWith("阜阳")) "阜阳 茶饮 咖啡" else "奶茶 咖啡 饮品") } +
            bakeryNames.distinct().map { CatalogPlace(it, PlaceKind.BAKERY, "烘焙 蛋糕 面包 糕点 甜品") } +
            supermarketNames.distinct().map { CatalogPlace(it, PlaceKind.SUPERMARKET) } +
            fuyangSupermarketNames.distinct().map { CatalogPlace(it, PlaceKind.SUPERMARKET, "阜阳 商超 便利店 菜市场") } +
            reviewedCommunityPlaces
        ).distinctBy { canonicalPlaceKey(it.name, it.kind) }

    /** Built-ins plus anonymous community additions fetched from OpenList. */
    val entries = mutableStateListOf<CatalogPlace>().apply { addAll(builtInEntries) }
    private val entryKeys = builtInEntries
        .mapTo(HashSet(builtInEntries.size * 2)) { canonicalPlaceKey(it.name, it.kind) }

    fun addCustomPlace(place: CatalogPlace) = mergeCustom(listOf(place))

    /**
     * Adds a whole downloaded/user catalog with one snapshot mutation.
     *
     * The former implementation searched the complete (large) built-in list for
     * every place and then emitted one Compose state update per addition. During
     * cold start this could occupy the main thread for more than a second.
     */
    @Synchronized
    fun mergeCustom(places: Iterable<CatalogPlace>) {
        val additions = places.mapNotNull { place ->
            val cleanName = place.name.trim()
            if (cleanName.isBlank() || place.kind == PlaceKind.OTHER) return@mapNotNull null
            val key = canonicalPlaceKey(cleanName, place.kind)
            if (!entryKeys.add(key)) return@mapNotNull null
            place.copy(
                name = canonicalPlaceName(cleanName, place.kind),
                keywords = place.keywords.ifBlank { "用户添加" }
            )
        }
        if (additions.isNotEmpty()) entries.addAll(additions)
    }

    fun isBuiltIn(name: String, kind: PlaceKind): Boolean = builtInEntries.any {
        canonicalPlaceKey(it.name, it.kind) == canonicalPlaceKey(name, kind)
    }

    fun search(query: String, kind: PlaceKind? = null): List<CatalogPlace> {
        val key = query.trim().lowercase()
        return entries.asSequence()
            .filter { kind == null || it.kind == kind }
            .filter {
                key.isBlank() ||
                    "${it.name} ${it.keywords} ${placeAliasSearchTerms(it.name, it.kind)}"
                        .lowercase()
                        .contains(key) ||
                    canonicalPlaceKey(query, it.kind) == canonicalPlaceKey(it.name, it.kind)
            }
            .distinctBy { canonicalPlaceKey(it.name, it.kind) }
            .toList()
    }
}
