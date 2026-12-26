package com.qinglv.health.data

enum class FoodCategory(val label: String) {
    STAPLE("主食"),
    PROTEIN("肉蛋奶"),
    DISH("家常菜"),
    PRODUCE("蔬果"),
    DRINK_SNACK("饮品零食")
}

data class FoodLibraryItem(
    val name: String,
    val category: FoodCategory,
    val defaultMealType: MealType,
    val servingDesc: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val keywords: String
)

object FoodDatabase {
    val allFoods: List<FoodLibraryItem> = listOf(
        // === 主食 (STAPLE) ===
        FoodLibraryItem("白米饭", FoodCategory.STAPLE, MealType.LUNCH, "1小碗 (150g)", 174, 4, 39, 0, "mifan rice fan"),
        FoodLibraryItem("糙米杂粮饭", FoodCategory.STAPLE, MealType.LUNCH, "1小碗 (150g)", 168, 4, 36, 1, "caomi zaliang fan"),
        FoodLibraryItem("藜麦饭", FoodCategory.STAPLE, MealType.LUNCH, "1小碗 (150g)", 180, 7, 32, 3, "limai quinoa"),
        FoodLibraryItem("玉米（水煮）", FoodCategory.STAPLE, MealType.BREAKFAST, "1根 (200g)", 186, 6, 38, 2, "yumi corn"),
        FoodLibraryItem("烤红薯", FoodCategory.STAPLE, MealType.BREAKFAST, "1个中等 (180g)", 162, 3, 38, 0, "hongshu digua"),
        FoodLibraryItem("蒸紫薯", FoodCategory.STAPLE, MealType.BREAKFAST, "1个 (150g)", 135, 2, 31, 0, "zishu"),
        FoodLibraryItem("蒸南瓜", FoodCategory.STAPLE, MealType.DINNER, "1块 (200g)", 52, 2, 12, 0, "nangua"),
        FoodLibraryItem("全麦吐司", FoodCategory.STAPLE, MealType.BREAKFAST, "2片 (70g)", 172, 7, 31, 2, "quanmai tusi mianbao"),
        FoodLibraryItem("白吐司面包", FoodCategory.STAPLE, MealType.BREAKFAST, "2片 (70g)", 192, 6, 35, 3, "tusi mianbao"),
        FoodLibraryItem("贝果（原味）", FoodCategory.STAPLE, MealType.BREAKFAST, "1个 (95g)", 245, 9, 48, 2, "beiguo bagel"),
        FoodLibraryItem("即食燕麦片", FoodCategory.STAPLE, MealType.BREAKFAST, "1份干重 (40g)", 152, 5, 27, 3, "yanmai oat"),
        FoodLibraryItem("燕麦牛奶配蓝莓", FoodCategory.STAPLE, MealType.BREAKFAST, "1碗 (300g)", 320, 14, 48, 8, "yanmai niunai lanmei"),
        FoodLibraryItem("白馒头", FoodCategory.STAPLE, MealType.BREAKFAST, "1个 (100g)", 223, 7, 47, 1, "mantou"),
        FoodLibraryItem("肉包子", FoodCategory.STAPLE, MealType.BREAKFAST, "1个 (90g)", 215, 9, 28, 7, "baozi roubao"),
        FoodLibraryItem("菜包子", FoodCategory.STAPLE, MealType.BREAKFAST, "1个 (90g)", 175, 5, 32, 3, "baozi caibao"),
        FoodLibraryItem("煎饼果子（不加脆）", FoodCategory.STAPLE, MealType.BREAKFAST, "1套", 390, 14, 52, 14, "jianbing guozi"),
        FoodLibraryItem("手抓饼（加蛋）", FoodCategory.STAPLE, MealType.BREAKFAST, "1份", 440, 13, 46, 22, "shouzhuabing"),
        FoodLibraryItem("小米粥", FoodCategory.STAPLE, MealType.BREAKFAST, "1碗 (250ml)", 115, 3, 24, 1, "xiaomizhou zhou"),
        FoodLibraryItem("白米粥", FoodCategory.STAPLE, MealType.BREAKFAST, "1碗 (250ml)", 105, 2, 23, 0, "baizhou zhou"),
        FoodLibraryItem("油条", FoodCategory.STAPLE, MealType.BREAKFAST, "1根 (65g)", 252, 5, 33, 11, "youtiao"),
        FoodLibraryItem("清汤面条", FoodCategory.STAPLE, MealType.LUNCH, "1碗 (300g)", 290, 9, 56, 3, "miantiao qingtangmian"),
        FoodLibraryItem("荞麦面（干重）", FoodCategory.STAPLE, MealType.LUNCH, "1把 (80g)", 272, 10, 56, 2, "qiaomaimian"),
        FoodLibraryItem("意大利面（番茄肉酱）", FoodCategory.STAPLE, MealType.LUNCH, "1盘 (320g)", 480, 20, 68, 14, "yimian pasta"),
        FoodLibraryItem("猪肉白菜水饺", FoodCategory.STAPLE, MealType.DINNER, "10个 (200g)", 380, 16, 46, 14, "shuijiao jiaozi"),
        FoodLibraryItem("鲜肉小馄饨", FoodCategory.STAPLE, MealType.BREAKFAST, "1碗 (12个)", 310, 14, 38, 11, "hundun wonton"),

        // === 肉蛋奶 (PROTEIN) ===
        FoodLibraryItem("水煮鸡蛋", FoodCategory.PROTEIN, MealType.BREAKFAST, "1个 (55g)", 78, 7, 1, 5, "jidan egg shuizhudan"),
        FoodLibraryItem("煎荷包蛋", FoodCategory.PROTEIN, MealType.BREAKFAST, "1个 (60g)", 118, 7, 1, 9, "jiandan hebaodan"),
        FoodLibraryItem("茶叶蛋", FoodCategory.PROTEIN, MealType.BREAKFAST, "1个 (55g)", 82, 7, 1, 5, "chayedan"),
        FoodLibraryItem("香煎鸡胸肉", FoodCategory.PROTEIN, MealType.LUNCH, "1块 (150g)", 215, 38, 1, 6, "jixiongrou chicken"),
        FoodLibraryItem("去皮卤鸡腿", FoodCategory.PROTEIN, MealType.LUNCH, "1只 (140g)", 220, 30, 2, 10, "jitui chicken"),
        FoodLibraryItem("酱牛肉", FoodCategory.PROTEIN, MealType.LUNCH, "1份 (100g)", 190, 31, 2, 6, "jiangniurou beef"),
        FoodLibraryItem("煎牛排（西冷/菲力）", FoodCategory.PROTEIN, MealType.DINNER, "1块 (150g)", 285, 36, 0, 15, "niupai steak beef"),
        FoodLibraryItem("水煮白灼虾", FoodCategory.PROTEIN, MealType.DINNER, "10只 (120g)", 112, 24, 1, 1, "baizhuoxia xia shrimp"),
        FoodLibraryItem("清蒸鲈鱼", FoodCategory.PROTEIN, MealType.DINNER, "1份 (180g)", 195, 34, 1, 6, "luyu fish"),
        FoodLibraryItem("香煎三文鱼", FoodCategory.PROTEIN, MealType.DINNER, "1块 (120g)", 248, 26, 0, 16, "sanwenyu salmon"),
        FoodLibraryItem("北豆腐 / 嫩豆腐", FoodCategory.PROTEIN, MealType.DINNER, "半盒 (150g)", 122, 12, 4, 6, "doufu tofu"),
        FoodLibraryItem("纯牛奶（全脂）", FoodCategory.PROTEIN, MealType.BREAKFAST, "1盒 (250ml)", 155, 8, 12, 8, "niunai milk"),
        FoodLibraryItem("脱脂 / 低脂牛奶", FoodCategory.PROTEIN, MealType.BREAKFAST, "1盒 (250ml)", 95, 8, 12, 1, "tuozhi dizhi niunai"),
        FoodLibraryItem("无糖豆浆", FoodCategory.PROTEIN, MealType.BREAKFAST, "1杯 (300ml)", 92, 9, 5, 4, "doujiang"),
        FoodLibraryItem("无糖希腊酸奶", FoodCategory.PROTEIN, MealType.SNACK, "1杯 (150g)", 130, 12, 9, 4, "suannai xila yogurt"),
        FoodLibraryItem("普通风味酸奶", FoodCategory.PROTEIN, MealType.SNACK, "1杯 (150g)", 148, 5, 22, 4, "suannai yogurt"),
        FoodLibraryItem("乳清蛋白粉", FoodCategory.PROTEIN, MealType.SNACK, "1勺 (30g)", 118, 24, 3, 1, "danbaifen protein"),

        // === 家常菜与外食 (DISH) ===
        FoodLibraryItem("煎鸡胸藜麦沙拉", FoodCategory.DISH, MealType.LUNCH, "1大碗 (350g)", 480, 42, 38, 14, "shala jixiong salad"),
        FoodLibraryItem("番茄牛肉杂粮饭", FoodCategory.DISH, MealType.LUNCH, "1份", 560, 32, 66, 16, "fanqie niurou fan"),
        FoodLibraryItem("番茄炒鸡蛋", FoodCategory.DISH, MealType.LUNCH, "1份 (200g)", 210, 11, 14, 13, "fanqie chaodan xihongshi"),
        FoodLibraryItem("西蓝花炒虾仁", FoodCategory.DISH, MealType.DINNER, "1份 (220g)", 185, 22, 9, 7, "xilanhua xiaren"),
        FoodLibraryItem("清炒时蔬（少油）", FoodCategory.DISH, MealType.DINNER, "1份 (200g)", 105, 4, 10, 6, "qingchao shishu qingcai"),
        FoodLibraryItem("蒜蓉空心菜 / 生菜", FoodCategory.DISH, MealType.DINNER, "1份 (200g)", 115, 4, 9, 7, "suanrong shengcai kongxincai"),
        FoodLibraryItem("青椒肉丝", FoodCategory.DISH, MealType.LUNCH, "1份 (200g)", 280, 18, 12, 18, "qingjiao rousi"),
        FoodLibraryItem("宫保鸡丁", FoodCategory.DISH, MealType.LUNCH, "1份 (220g)", 360, 24, 22, 20, "gongbao jiding"),
        FoodLibraryItem("鱼香肉丝", FoodCategory.DISH, MealType.LUNCH, "1份 (220g)", 375, 17, 28, 22, "yuxiang rousi"),
        FoodLibraryItem("麻婆豆腐", FoodCategory.DISH, MealType.LUNCH, "1份 (220g)", 265, 16, 12, 17, "mapo doufu"),
        FoodLibraryItem("红烧肉", FoodCategory.DISH, MealType.LUNCH, "4块 (120g)", 420, 15, 12, 35, "hongshaorou"),
        FoodLibraryItem("酸菜鱼（不含饭）", FoodCategory.DISH, MealType.DINNER, "1人份 (300g)", 340, 32, 8, 20, "suancaiyu"),
        FoodLibraryItem("虾仁豆腐菌菇汤", FoodCategory.DISH, MealType.DINNER, "1大碗 (380g)", 240, 26, 14, 8, "doufu jungu tang"),
        FoodLibraryItem("紫菜蛋花汤", FoodCategory.DISH, MealType.DINNER, "1碗 (250ml)", 68, 5, 4, 3, "zicai danhua tang"),
        FoodLibraryItem("兰州牛肉面", FoodCategory.DISH, MealType.LUNCH, "1大碗", 540, 24, 82, 12, "lanzhou niuroumian lamian"),
        FoodLibraryItem("红烧牛肉面", FoodCategory.DISH, MealType.LUNCH, "1大碗", 620, 26, 84, 20, "hongshao niuroumian"),
        FoodLibraryItem("黄焖鸡米饭（小份）", FoodCategory.DISH, MealType.LUNCH, "1份含饭", 690, 34, 78, 26, "huangmenji"),
        FoodLibraryItem("隆江猪脚饭", FoodCategory.DISH, MealType.LUNCH, "1份含饭", 780, 32, 82, 36, "zhujiaofan"),
        FoodLibraryItem("轻食麻辣烫（清汤少麻酱）", FoodCategory.DISH, MealType.DINNER, "1碗 (450g)", 430, 28, 42, 16, "malatang"),
        FoodLibraryItem("经典麻辣烫（含麻酱）", FoodCategory.DISH, MealType.DINNER, "1碗 (500g)", 650, 26, 58, 34, "malatang majiang"),
        FoodLibraryItem("鸡肉卷 / 轻食卷饼", FoodCategory.DISH, MealType.LUNCH, "1个 (220g)", 390, 24, 42, 13, "jiroujuan juanbing"),
        FoodLibraryItem("赛百味式鸡胸三明治", FoodCategory.DISH, MealType.LUNCH, "6寸 (230g)", 365, 25, 46, 8, "sanmingzhi sandwich"),
        FoodLibraryItem("牛肉汉堡", FoodCategory.DISH, MealType.LUNCH, "1个", 520, 26, 44, 26, "hanbao burger"),
        FoodLibraryItem("关东煮（萝卜魔芋蛋）", FoodCategory.DISH, MealType.DINNER, "5串拼盘", 210, 14, 22, 6, "guandongzhu"),
        FoodLibraryItem("清蒸鲈鱼 + 西兰花", FoodCategory.DISH, MealType.DINNER, "1份轻食组合", 340, 36, 14, 14, "luyu xilanhua"),

        // === 蔬果 (PRODUCE) ===
        FoodLibraryItem("苹果", FoodCategory.PRODUCE, MealType.SNACK, "1个中等 (200g)", 106, 1, 27, 0, "pingguo apple"),
        FoodLibraryItem("香蕉", FoodCategory.PRODUCE, MealType.SNACK, "1根 (120g可食)", 108, 1, 27, 0, "xiangjiao banana"),
        FoodLibraryItem("蓝莓", FoodCategory.PRODUCE, MealType.SNACK, "1小盒 (100g)", 57, 1, 14, 0, "lanmei blueberry"),
        FoodLibraryItem("草莓", FoodCategory.PRODUCE, MealType.SNACK, "10颗 (150g)", 48, 1, 11, 0, "caomei strawberry"),
        FoodLibraryItem("圣女果 / 小番茄", FoodCategory.PRODUCE, MealType.SNACK, "15颗 (150g)", 38, 2, 8, 0, "shengnvguo xiaofanqie"),
        FoodLibraryItem("黄瓜", FoodCategory.PRODUCE, MealType.SNACK, "1根 (180g)", 28, 1, 6, 0, "huanggua cucumber"),
        FoodLibraryItem("橙子", FoodCategory.PRODUCE, MealType.SNACK, "1个 (200g)", 94, 2, 23, 0, "chengzi orange"),
        FoodLibraryItem("猕猴桃 / 奇异果", FoodCategory.PRODUCE, MealType.SNACK, "1个 (100g)", 61, 1, 15, 0, "mihoutao kiwi"),
        FoodLibraryItem("西瓜", FoodCategory.PRODUCE, MealType.SNACK, "2块 (250g)", 76, 1, 19, 0, "xigua watermelon"),
        FoodLibraryItem("牛油果", FoodCategory.PRODUCE, MealType.BREAKFAST, "半个 (75g)", 120, 2, 6, 11, "niuyouguo avocado"),
        FoodLibraryItem("葡萄 / 提子", FoodCategory.PRODUCE, MealType.SNACK, "1小串 (150g)", 102, 1, 25, 0, "putao tizi grape"),
        FoodLibraryItem("水蜜桃", FoodCategory.PRODUCE, MealType.SNACK, "1个 (180g)", 76, 2, 18, 0, "taozi peach"),
        FoodLibraryItem("火龙果", FoodCategory.PRODUCE, MealType.SNACK, "半个 (180g)", 98, 2, 23, 0, "huolongguo"),
        FoodLibraryItem("水煮西兰花", FoodCategory.PRODUCE, MealType.DINNER, "1份 (150g)", 52, 5, 10, 1, "xilanhua broccoli"),
        FoodLibraryItem("凉拌木耳", FoodCategory.PRODUCE, MealType.DINNER, "1小碟 (120g)", 86, 2, 10, 4, "muer"),

        // === 饮品与零食 (DRINK_SNACK) ===
        FoodLibraryItem("冰美式咖啡（无糖）", FoodCategory.DRINK_SNACK, MealType.BREAKFAST, "1杯 (400ml)", 10, 0, 2, 0, "meishi kafei coffee americano"),
        FoodLibraryItem("冰拿铁（无糖牛奶）", FoodCategory.DRINK_SNACK, MealType.SNACK, "1杯 (400ml)", 165, 9, 14, 8, "natie kafei latte"),
        FoodLibraryItem("燕麦拿铁（无糖）", FoodCategory.DRINK_SNACK, MealType.SNACK, "1杯 (400ml)", 155, 3, 24, 5, "yanmainatie oat latte"),
        FoodLibraryItem("生椰拿铁（不额外加糖）", FoodCategory.DRINK_SNACK, MealType.SNACK, "1杯 (400ml)", 245, 3, 28, 13, "shengyenatie coconut"),
        FoodLibraryItem("珍珠奶茶（正常糖）", FoodCategory.DRINK_SNACK, MealType.SNACK, "1大杯 (500ml)", 480, 5, 78, 16, "naicha zhenzhu boba"),
        FoodLibraryItem("轻乳茶 / 鲜奶茶（微糖）", FoodCategory.DRINK_SNACK, MealType.SNACK, "1杯 (450ml)", 215, 6, 32, 7, "naicha qingrucha"),
        FoodLibraryItem("无糖乌龙茶 / 绿茶", FoodCategory.DRINK_SNACK, MealType.SNACK, "1瓶 (500ml)", 0, 0, 0, 0, "wulongcha lvcha tea"),
        FoodLibraryItem("零度 / 无糖可乐", FoodCategory.DRINK_SNACK, MealType.SNACK, "1听 (330ml)", 0, 0, 0, 0, "kele wutang cola"),
        FoodLibraryItem("普通可乐 / 碳酸饮料", FoodCategory.DRINK_SNACK, MealType.SNACK, "1听 (330ml)", 142, 0, 35, 0, "kele cola"),
        FoodLibraryItem("每日原味混合坚果", FoodCategory.DRINK_SNACK, MealType.SNACK, "1小包 (25g)", 152, 5, 6, 13, "jianguo nuts"),
        FoodLibraryItem("黑巧克力（70%以上）", FoodCategory.DRINK_SNACK, MealType.SNACK, "2小块 (20g)", 114, 2, 9, 8, "qiaokeli chocolate"),
        FoodLibraryItem("蛋白棒", FoodCategory.DRINK_SNACK, MealType.SNACK, "1根 (50g)", 190, 18, 16, 6, "danbaibang"),
        FoodLibraryItem("低脂鸡胸肉丸", FoodCategory.DRINK_SNACK, MealType.SNACK, "1袋 (60g)", 85, 14, 4, 2, "jixiongrouwan"),
        FoodLibraryItem("魔芋爽 / 魔芋零食", FoodCategory.DRINK_SNACK, MealType.SNACK, "2小包 (36g)", 48, 1, 5, 3, "moyushuang"),
        FoodLibraryItem("薯片", FoodCategory.DRINK_SNACK, MealType.SNACK, "1小袋 (45g)", 242, 3, 25, 14, "shupian chips"),
        FoodLibraryItem("奶油小蛋糕", FoodCategory.DRINK_SNACK, MealType.SNACK, "1块 (100g)", 360, 6, 44, 18, "dangao cake"),
        FoodLibraryItem("烤肠 / 淀粉肠", FoodCategory.DRINK_SNACK, MealType.SNACK, "1根 (75g)", 215, 7, 16, 14, "kaochang dianfenchang"),
        FoodLibraryItem("啤酒", FoodCategory.DRINK_SNACK, MealType.DINNER, "1听 (330ml)", 138, 1, 11, 0, "pijiu beer")
    )

    fun search(query: String, category: FoodCategory? = null): List<FoodLibraryItem> {
        val q = query.trim().lowercase()
        return allFoods.filter { item ->
            val matchCategory = category == null || item.category == category
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.keywords.lowercase().contains(q) ||
                item.category.label.contains(q)
            matchCategory && matchQuery
        }
    }
}
