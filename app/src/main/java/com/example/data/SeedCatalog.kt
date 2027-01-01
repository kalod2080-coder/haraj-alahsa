package com.example.data

import com.google.firebase.Timestamp

const val SEED_LISTING_PREFIX = "seed_v1_"

data class SeedListingSpec(
    val id: String,
    val title: String,
    val description: String,
    val price: Long,
    val category: String,
    val district: String,
    val sellerName: String,
    val imageKey: String,
    val pinned: Boolean,
    val viewsCount: Long,
    val serialNumber: Long,
    val verifiedSeller: Boolean
)

/**
 * 50 realistic, diverse marketplace seed listings spanning all 11 categories
 * and 17 Al-Ahsa / Eastern Province locations.
 * All listings intentionally contain NO phone numbers (in-app chat only).
 * The first 6 items (seed_v1_01..seed_v1_06) are pinned to feature on Home.
 */
object SeedCatalog {
    val ITEMS: List<SeedListingSpec> = listOf(
        // === First 6 Pinned Showcase Listings ===
        SeedListingSpec(
            id = "seed_v1_01",
            title = "تويوتا كامري 2023 GLE فل كامل وكالة",
            description = "كامري 2023 لون أبيض لؤلؤي ممشى 42 ألف كم فقط، بودي وكالة خالي من الرش والحوادث. فتحة سقف، رادار، تشغيل بصمة، شاشة وكاميرا خلفية. الصيانة منتظمة في الوكالة والفحص والاستمارة سارية.",
            price = 108000L,
            category = "سيارات",
            district = "الهفوف",
            sellerName = "معرض نخبة الأحساء للسيارات",
            imageKey = "img_ahsa_car",
            pinned = true,
            viewsCount = 542L,
            serialNumber = 200101L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_02",
            title = "تويوتا هايلكس غمارتين دبل 2022 نظيف جداً",
            description = "هايلكس دبل بنزين قير عادي موديل 2022، محركات وشاصي وبدي على الشرط. ممشى 68 ألف كم، إطارات جديدة وتكييف ممتاز، جاهز للاستخدام والسفر. التواصل عبر المحادثة داخل التطبيق فقط.",
            price = 119000L,
            category = "سيارات",
            district = "المبرز",
            sellerName = "أبو فهد للسيارات",
            imageKey = "img_ahsa_car",
            pinned = true,
            viewsCount = 489L,
            serialNumber = 200102L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_03",
            title = "أرض سكنية في السلمانية على شارع 20",
            description = "أرض سكنية مستوية بصك إلكتروني جاهز للإفراغ في حي السلمانية، مساحة 520 متر مربع واجهة شرقية قريبة من المدارس والمسجد والخدمات التجارية. السعر شامل الضريبة والوساطة.",
            price = 780000L,
            category = "عقارات",
            district = "السلمانية",
            sellerName = "مكتب واحة السلمانية العقاري",
            imageKey = "img_ahsa_villa",
            pinned = true,
            viewsCount = 615L,
            serialNumber = 200103L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_04",
            title = "دبلكس مودرن فاخر في حي محاسن",
            description = "دبلكس جديد تشطيب حديث بمساحة 330 متر مربع، دورين وملحق مع مصعد مؤسس وكراج داخلي. مجلس رجال وصالة واسعة ومطبخ راكب و5 غرف نوم ماستر. جميع الضمانات الإنشائية والكهربائية متوفرة.",
            price = 1280000L,
            category = "عقارات",
            district = "محاسن",
            sellerName = "دار المحاسن للعقار",
            imageKey = "img_ahsa_villa",
            pinned = true,
            viewsCount = 734L,
            serialNumber = 200104L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_05",
            title = "تمر خلاص الأحساء فاخر درجة أولى",
            description = "خلاص أحسائي صافي حبة كبيرة ولون أشقر ذهبي من إنتاج مزارعنا لهذا الموسم. مكبوس يدوياً ومغلف بتغليف مفرغ من الهواء لحفظ الطراوة، الكرتون 8 كيلو جاهز للشحن والتوصيل.",
            price = 185L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "العيون",
            sellerName = "مزارع العيون الذهبية",
            imageKey = "img_ahsa_dates",
            pinned = true,
            viewsCount = 468L,
            serialNumber = 200105L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_06",
            title = "آيفون 15 برو ماكس 256 جيجا تيتانيوم طبيعي",
            description = "جهاز نظيف جداً استخدام شخصي خفيف، نسبة البطارية 96% بدون أي خدوش. كامل الأغراض والكرتون الأصلي والفاتورة سارية الضمان. التسليم يداً بيد بعد المعاينة والفحص.",
            price = 3850L,
            category = "أجهزة وإلكترونيات",
            district = "الخبر",
            sellerName = "متجر ركن التقنية",
            imageKey = "img_ahsa_electronics",
            pinned = true,
            viewsCount = 527L,
            serialNumber = 200106L,
            verifiedSeller = true
        ),

        // === سيارات (6 additional = 8 total) ===
        SeedListingSpec(
            id = "seed_v1_07",
            title = "تويوتا لاندكروزر GXR نظيف وكالة",
            description = "لاندكروزر GXR ثمانية سلندر، محركات وقير ودبل بحالة ممتازة جداً. بودي خالي من الصدمات، داخلية جلد نظيفة، ثلاجة وشاشات خلفية. جاهز للفحص في أي مركز معتمد.",
            price = 215000L,
            category = "سيارات",
            district = "الدمام",
            sellerName = "معرض الشرقية المعتمد",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 398L,
            serialNumber = 200107L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_08",
            title = "هيونداي سوناتا 2024 سمارت بلس",
            description = "سوناتا الشكل الجديد 2024 ممشى قليل 19 ألف كم، شاشة بانوراما، مثبت سرعة ذكي، حساسات أمامية وخلفية. تحت ضمان الوكيل بالكامل مع صيانتها الدورية الموثقة.",
            price = 104000L,
            category = "سيارات",
            district = "الظهران",
            sellerName = "خالد الدوسري",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 312L,
            serialNumber = 200108L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_09",
            title = "فورد تورس 2021 أمبيانتي نظيفة",
            description = "فورد تورس 2021 اقتصادية ومريحة جداً للسفر، بودي بلد باستثناء رش تجميلي بسيط بالرفرف. كفرات جديدة وبطارية جديدة، التكييف ثلج ولا توجد أي أعطال ميكانيكية.",
            price = 74000L,
            category = "سيارات",
            district = "القطيف",
            sellerName = "سعيد العلي",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 264L,
            serialNumber = 200109L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_10",
            title = "جمس سييرا غمارة دبل Z71 بحالة ممتازة",
            description = "سييرا Z71 دبل أرضي، فل كامل شاشة وكاميرا خلفية وحوض ملبس حماية. استخدام مدينة نظيف وبدون تعديلات، الفحص الدوري جديد والاستمارة سارية.",
            price = 126000L,
            category = "سيارات",
            district = "الجفر",
            sellerName = "أبو سلطان الأحسائي",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 289L,
            serialNumber = 200110L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_11",
            title = "نيسان باترول بلاتينيوم نظيف جداً",
            description = "باترول بلاتينيوم ماكينة 400، كاميرات 360 درجة، رادار وتبريد مقاعد، سقف بانوراما. جميع الصيانات الدورية منفذة في مركز متخصص، جاهز للسوم أو البيع الصامل.",
            price = 162000L,
            category = "سيارات",
            district = "الطرف",
            sellerName = "حمد المري",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 341L,
            serialNumber = 200111L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_12",
            title = "كيا K5 2023 نص فل بانوراما",
            description = "كيا K5 موديل 2023 لون رمادي مميز، سقف بانوراما، كاميرا خلفية، شاحن لاسلكي وحساسات محيطية. ممشى 31 ألف كم، بودي وكالة مع عازل حراري أصلي.",
            price = 89000L,
            category = "سيارات",
            district = "الهفوف",
            sellerName = "عبدالرحمن العتيبي",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 225L,
            serialNumber = 200112L,
            verifiedSeller = false
        ),

        // === عقارات (4 additional = 6 total) ===
        SeedListingSpec(
            id = "seed_v1_13",
            title = "شقة تمليك فاخرة في المبرز",
            description = "شقة تمليك دور أول بمساحة 175 متر مربع، مجلس وصالة ومطبخ 3 غرف نوم منها غرفة ماستر و3 دورات مياه. موقف خاص ومصعد متوفر، موقع هادئ وقريب من الجامعات والأسواق.",
            price = 520000L,
            category = "عقارات",
            district = "المبرز",
            sellerName = "مكتب المبرز العقاري",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 294L,
            serialNumber = 200113L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_14",
            title = "مزرعة نخيل منتجة في العمران",
            description = "مزرعة بصك شرعي بمساحة 6500 متر مربع تضم أكثر من 180 نخلة مثمرة من أصناف الخلاص والشيشي والرزيز. متوفر بئر وشبكة ري بالتنقيط واستراحة صغيرة ومستودع أدوات.",
            price = 1650000L,
            category = "عقارات",
            district = "العمران",
            sellerName = "أبو ناصر للعقار الزراعي",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 418L,
            serialNumber = 200114L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_15",
            title = "استراحة عائلية مؤثثة بالكامل في الجفر",
            description = "استراحة مسورة بمساحة 1200 متر مربع في الجفر، مسبح كبير مغطى ومجلسين وجلسات خارجية خضراء وألعاب أطفال ومطبخ مجهز بالكامل. مناسبة للاستخدام العائلي أو الاستثمار اليومي.",
            price = 890000L,
            category = "عقارات",
            district = "الجفر",
            sellerName = "عقارات شرق الأحساء",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 306L,
            serialNumber = 200115L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_16",
            title = "شقة للإيجار السنوي في الخبر قريبة من الكورنيش",
            description = "شقة عائلية نظيفة ومجددة مكونة من 3 غرف وصالة ومطبخ راكب و3 دورات مياه، مكيفات سبليت راكبة وحراسة على مدار الساعة. الإيجار السنوي على دفعتين أو شهرية.",
            price = 34000L,
            category = "عقارات",
            district = "الخبر",
            sellerName = "مكتب دانة الشرقية للعقار",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 278L,
            serialNumber = 200116L,
            verifiedSeller = true
        ),

        // === تمر الأحساء ومنتجات زراعية (5 additional = 6 total) ===
        SeedListingSpec(
            id = "seed_v1_17",
            title = "تمر شيشي ملكي فرز أول إنتاج الحليلة",
            description = "شيشي أحسائي طازج بنكهة مميزة ولون طبيعي نظيف، خالي من القشور والشوائب. معبأ في عبوات محكمة بوزن 8 كيلو للكرتون، مناسب للضيافة والهدايا الفاخرة.",
            price = 160L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "الحليلة",
            sellerName = "تمور واحة الحليلة",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 231L,
            serialNumber = 200117L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_18",
            title = "دبس تمر أحسائي صافي طبيعي 100%",
            description = "دبس خلاص طبيعي ثقيل القوام بدون أي سكريات مضافة أو مواد حافظة، محضر منزلياً على الطريقة الأحسائية الأصيلة. متوفر عبوة لتر ونصف لتر مع تسليم سريع.",
            price = 45L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "القارة",
            sellerName = "خيرات جبل القارة",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 197L,
            serialNumber = 200118L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_19",
            title = "ليمون حساوي طازج مقطوف يومياً",
            description = "ليمون حساوي بلدي غني بالعصير وذو رائحة عطرية قوية، قطاف الصباح مباشرة من المزرعة. متوفر بالكيس الكبير أو الكرتون للبيوت والمطاعم.",
            price = 65L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "البطالية",
            sellerName = "مزرعة النخيل والليمون",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 184L,
            serialNumber = 200119L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_20",
            title = "أرز حساوي بلدي درجة أولى محصول جديد",
            description = "أرز حساوي أصلي حبة صافية ومجفف طبيعياً تحت الشمس، غني بالقيمة الغذائية ومثالي للكبسة والأطباق الشعبية. الكيس بوزن 5 كيلو ومعبأ بعناية.",
            price = 195L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "الشعبة",
            sellerName = "مزارع الشعبة التراثية",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 276L,
            serialNumber = 200120L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_21",
            title = "فسائل نخيل خلاص مضمونة الصنف",
            description = "فسائل نخيل خلاص أحسائي قوية الجذور ومقلوعة بطريقة علمية سليمة مع ضمان الصنف والنظافة من السوسة. متوفرة كميات للحدائق المنزلية والمزارع الكبيرة.",
            price = 140L,
            category = "تمر الأحساء ومنتجات زراعية",
            district = "الكلابية",
            sellerName = "مشتل الكلابية الزراعي",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 208L,
            serialNumber = 200121L,
            verifiedSeller = false
        ),

        // === أجهزة وإلكترونيات (5 additional = 6 total) ===
        SeedListingSpec(
            id = "seed_v1_22",
            title = "سامسونج S24 الترا 512 جيجا بحالة الجديد",
            description = "جهاز سامسونج جالكسي S24 ألترا مع قلم S Pen الأصلي وذاكرة 512 جيجا. خالي من الكسور والخدوش، بطارية ممتازة وكامل الملحقات مع كرتونه الأصلي.",
            price = 3650L,
            category = "أجهزة وإلكترونيات",
            district = "الدمام",
            sellerName = "فهد السبيعي",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 319L,
            serialNumber = 200122L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_23",
            title = "بلايستيشن 5 سليم مع يدين تحكم أصلية",
            description = "جهاز PS5 Slim نسخة الأقراص استخدام بسيط جداً، نظيف بدون صوت أو حرارة. يشمل يدين تحكم أصلية وكيبل HDMI عالي السرعة وجميع الأسلاك الأصلية.",
            price = 1750L,
            category = "أجهزة وإلكترونيات",
            district = "الهفوف",
            sellerName = "عمر العبدالله",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 403L,
            serialNumber = 200123L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_24",
            title = "لابتوب ماك بوك برو M3 حجم 14 إنش",
            description = "ماك بوك برو معالج M3 رام 16 جيجا وتخزين 512 جيجا SSD، دورات شحن البطارية أقل من 25 دورة. مناسب للمونتاج والبرمجة والتصميم مع الشاحن الأصلي والكرتون.",
            price = 6200L,
            category = "أجهزة وإلكترونيات",
            district = "الظهران",
            sellerName = "معرض عالم الحاسب",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 356L,
            serialNumber = 200124L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_25",
            title = "شاشة سامسونج 65 بوصة سمارت 4K كريستال",
            description = "شاشة سامسونج 65 بوصة دقة 4K حقيقية مع تطبيقات يوتيوب وشاهد ونتفليكس، الريموت الذكي الأصلي والحامل الجداري مرفق. الصورة والصوت بحالة المصنع.",
            price = 2100L,
            category = "أجهزة وإلكترونيات",
            district = "المبرز",
            sellerName = "يوسف الحماد",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 247L,
            serialNumber = 200125L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_26",
            title = "كاميرا كانون احترافية مع عدسة 50mm وشنطة",
            description = "كاميرا كانون DSLR نظيفة جداً لتصوير المناسبات والمنتجات، عدد الشتر قليل جداً. تأتي مع عدسة بورتريه 50mm وعدسة الكيت الأساسية وبطارية إضافية وشنطة حماية.",
            price = 2450L,
            category = "أجهزة وإلكترونيات",
            district = "القطيف",
            sellerName = "استوديو الضوء للتصوير",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 192L,
            serialNumber = 200126L,
            verifiedSeller = false
        ),

        // === أثاث ومفروشات (5 total) ===
        SeedListingSpec(
            id = "seed_v1_27",
            title = "مجلس عربي ملكي تفصيل فاخر بحالة جديدة",
            description = "مجلس عربي أرضي مفصل بقماش مخمل درجة أولى وإسفنج مضغوط مريح مع مراكي وسجاد متناسق. المقاس يكفي 14 شخصاً، استخدام محدود جداً للضيوف فقط.",
            price = 3900L,
            category = "أثاث ومفروشات",
            district = "محاسن",
            sellerName = "أم محمد للأثاث",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 213L,
            serialNumber = 200127L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_28",
            title = "طقم كنب مودرن 7 أشخاص مع طاولات وسط",
            description = "كنب صالة عصري مريح بلون بيج رمادي يسهل تنظيفه، يتسع لسبعة أشخاص مع 4 خداديات زخرفية وطاولة وسط رخامية وطاولتي خدمة. بحالة شبه جديدة.",
            price = 2750L,
            category = "أثاث ومفروشات",
            district = "السلمانية",
            sellerName = "ناصر العجمي",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 179L,
            serialNumber = 200128L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_29",
            title = "غرفة نوم كاملة خشب زان متين",
            description = "غرفة نوم فاخرة مكونة من سرير كينج مع مرتبة طبية، دولاب 6 أبواب بمرآة وسطية، تسريحة مع كرسي وعدد 2 كومودينة. الخشب زان طبيعي متين وخالي من العيوب.",
            price = 4400L,
            category = "أثاث ومفروشات",
            district = "الهفوف",
            sellerName = "مفروشات الواحة",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 205L,
            serialNumber = 200129L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_30",
            title = "طاولة طعام رخام طبيعي 8 كراسي",
            description = "طاولة طعام فاخرة سطح رخام مقاوم للخدش مع قواعد ذهبية مطفية و8 كراسي مخملية مبطنة بشكل مريح جداً. البيع لداعي السفر والانتقال.",
            price = 3200L,
            category = "أثاث ومفروشات",
            district = "الخبر",
            sellerName = "طارق الزهراني",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 166L,
            serialNumber = 200130L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_31",
            title = "مكيفات سبليت جري 24 وحدة حار بارد",
            description = "مكيفان سبليت جري أصلي كمبروسر كبير موفر للطاقة، تبريد ثلج وصيانة دورية منتظمة. السعر للمكيف الواحد مع إمكانية المعاينة قبل الفك.",
            price = 1850L,
            category = "أثاث ومفروشات",
            district = "المبرز",
            sellerName = "سالم القحطاني",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 288L,
            serialNumber = 200131L,
            verifiedSeller = false
        ),

        // === مواشي وطيور وحيوانات (5 total) ===
        SeedListingSpec(
            id = "seed_v1_32",
            title = "نعيمي طيّب ومشروط سليم من الأمراض",
            description = "خاروف نعيمي بلدي جبر وصحته ممتازة، تربية مزرعة على الشعير والبرسيم النظيف. سليم ومشروط من جميع العيوب، مناسب للثلاجة أو الضيافة.",
            price = 1450L,
            category = "مواشي وطيور وحيوانات",
            district = "العيون",
            sellerName = "مراح العيون للحلال",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 264L,
            serialNumber = 200132L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_33",
            title = "حاشي بلدي سمين تربية برية",
            description = "حاشي بلدي عمره 9 أشهر لحمه طري وسمين تربية نظيفة في البر والمزرعة. متاح للمعاينة على الطبيعة في حظيرتنا شرق العمران، والبيع سمح للصامل.",
            price = 4800L,
            category = "مواشي وطيور وحيوانات",
            district = "العمران",
            sellerName = "أبو راشد المري",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 311L,
            serialNumber = 200133L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_34",
            title = "تيس عارضي فحل منتج وجرم طيب",
            description = "تيس عارضي فحل سلالة طيبة، جرمه ممتاز وراسه فاخر وشعرته صافية. مطعم وسليم من الأمراض ومشروط القريع والإنتاج.",
            price = 2200L,
            category = "مواشي وطيور وحيوانات",
            district = "الطرف",
            sellerName = "حلال الطرف الطيب",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 198L,
            serialNumber = 200134L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_35",
            title = "طيور كاسكو أليفة هدد وكلام واضح",
            description = "طير كاسكو أفريقي رمادي أليف جداً يطلع على اليد وينطق أكثر من 20 كلمة بوضوح. محجل وصحته ممتازة، البيع مع القفص الكبير وملحقاته كاملة.",
            price = 3400L,
            category = "مواشي وطيور وحيوانات",
            district = "القطيف",
            sellerName = "هواية طيور الشرقية",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 242L,
            serialNumber = 200135L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_36",
            title = "حمام زاجل وقطايف منتجة بصحة ممتازة",
            description = "مجموعة أزواج حمام زاجل وقطايف منتجة ومطعمة، ألوان جميلة وصحة نشيطة. متاح بيع الجملة أو التفريد حسب رغبة المشتري.",
            price = 180L,
            category = "مواشي وطيور وحيوانات",
            district = "الحليلة",
            sellerName = "مربي حمام الحليلة",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 154L,
            serialNumber = 200136L,
            verifiedSeller = false
        ),

        // === معدات ثقيلة (4 total) ===
        SeedListingSpec(
            id = "seed_v1_37",
            title = "شيول كاتربيلر نظيف جاهز للعمل",
            description = "شيول كاتربيلر بحالة ميكانيكية ممتازة، ماكينة وطرمبات وهيدروليك على الشرط بدون تهريبات. إطارات قوية وكابينة مكيفة، جاهز لمواقع المشاريع والمقاولات.",
            price = 185000L,
            category = "معدات ثقيلة",
            district = "الدمام",
            sellerName = "مؤسسة رواد المعدات الثقيلة",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 273L,
            serialNumber = 200137L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_38",
            title = "بوبكات S570 نظيفة مع كامل الملحقات",
            description = "معدة بوبكات S570 استخدام خفيف وساعات عمل قليلة، صيانة دورية كاملة وتكييف بارد. معها باكت قياسي وإمكانية توفير شوكة أو دقاق حسب الاتفاق.",
            price = 92000L,
            category = "معدات ثقيلة",
            district = "الجفر",
            sellerName = "معدات الأحساء الحديثة",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 229L,
            serialNumber = 200138L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_39",
            title = "مولد كهرباء كاتم صوت 100 كيلو وات",
            description = "مولد كهرباء ديزل كاتم للصوت قدرة 100KVA، محرك نظيف وتوليد ثابت ومناسب للمزارع والاستراحات والورش والمشاريع المؤقتة. يعمل بدون دخان أو أعطال.",
            price = 38500L,
            category = "معدات ثقيلة",
            district = "الشعبة",
            sellerName = "أبو بدر للمولدات",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 187L,
            serialNumber = 200139L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_40",
            title = "رافعة شوكية تويوتا 3 طن ديزل",
            description = "فوركلفت تويوتا 3 طن مستوردة نظيفة جداً، برج رفع عالي وصيانة كاملة للهيدروليك والماكينة. مناسبة للمستودعات والمصانع، الفحص متاح بالموقع.",
            price = 54000L,
            category = "معدات ثقيلة",
            district = "الظهران",
            sellerName = "شركة الخليج للمعدات",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 165L,
            serialNumber = 200140L,
            verifiedSeller = true
        ),

        // === مستلزمات شخصية (3 total) ===
        SeedListingSpec(
            id = "seed_v1_41",
            title = "ساعة كلاسيكية فاخرة تقليد درجة أولى",
            description = "ساعة رجالية أوتوماتيك تقليد درجة أولى (ماستر كوالتي) تصميم كلاسيكي فخم بزجاج مقاوم للخدش وسوار ستانلس ستيل مصقول، تأتي مع علبة أنيقة مناسبة للإهداء.",
            price = 650L,
            category = "مستلزمات شخصية",
            district = "الخبر",
            sellerName = "متجر أناقة الشرق",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 219L,
            serialNumber = 200141L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_42",
            title = "عود كمبودي فاخر دقة قديمة",
            description = "عود كمبودي محسن نخب أول رائحة فواحة وثابتة جداً للمناسبات والأعياد والمساجد. متوفر بالأوقية أو الثمن مع إمكانية التجربة قبل الشراء.",
            price = 420L,
            category = "مستلزمات شخصية",
            district = "الهفوف",
            sellerName = "دار العود والطيب",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 194L,
            serialNumber = 200142L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_43",
            title = "طقم عطور شرقية فاخرة للهدايا",
            description = "طقم يحتوي على 3 عطور شرقية مركزة بثبات يدوم طويلاً (عود، عنبر، مسك أبيض) داخل صندوق هدايا فاخر مناسب للأعراس والمناسبات الخاصة.",
            price = 290L,
            category = "مستلزمات شخصية",
            district = "الكلابية",
            sellerName = "ركن العطور الملكية",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 148L,
            serialNumber = 200143L,
            verifiedSeller = false
        ),

        // === وظائف وخدمات (3 total) ===
        SeedListingSpec(
            id = "seed_v1_44",
            title = "معلم دهانات وديكورات داخلية في الأحساء",
            description = "تنفيذ جميع أعمال الدهانات الداخلية والخارجية، بديل الرخام، بديل الخشب، ورق الجدران والجبس بورد بدقة عالية وأسعار منافسة. نخدم جميع أحياء وقرى الأحساء.",
            price = 0L,
            category = "وظائف وخدمات",
            district = "المبرز",
            sellerName = "مؤسسة لمسات للديكور",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 176L,
            serialNumber = 200144L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_45",
            title = "فني صيانة تكييف مركزي وسبليت معتمد",
            description = "تنظيف وغسيل مكيفات سبليت ومركزي، تعبئة فريون أصلي، إصلاح أعطال الكهرباء والتمديد النحاسي مع ضمان على الخدمة في جميع مناطق الأحساء.",
            price = 0L,
            category = "وظائف وخدمات",
            district = "القارة",
            sellerName = "صيانة البرودة السريعة",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 203L,
            serialNumber = 200145L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_46",
            title = "نقل عفش مع الفك والتركيب بالشرقية",
            description = "خدمة نقل أثاث آمنة داخل الأحساء والدمام والخبر والظهران والقطيف مع فك وتركيب غرف النوم والمطابخ وتغليف احترافي ضد الكسر والخدش.",
            price = 0L,
            category = "وظائف وخدمات",
            district = "الدمام",
            sellerName = "الأمانة لنقل الأثاث",
            imageKey = "img_ahsa_car",
            pinned = false,
            viewsCount = 259L,
            serialNumber = 200146L,
            verifiedSeller = false
        ),

        // === أطعمة ومشروبات (2 total) ===
        SeedListingSpec(
            id = "seed_v1_47",
            title = "عسل سدر جبلي أصلي مضمون الفحص",
            description = "عسل سدر طبيعي 100% قطفة جديدة، طعم مميز وقوام ثقيل ومفحوص مخبرياً وخالي من أي إضافات أو تغذية صناعية. العبوة 1 كيلو مع ضمان الاسترجاع.",
            price = 280L,
            category = "أطعمة ومشروبات",
            district = "البطالية",
            sellerName = "مناحل الجبل الصافي",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 211L,
            serialNumber = 200147L,
            verifiedSeller = true
        ),
        SeedListingSpec(
            id = "seed_v1_48",
            title = "قهوة سعودية محمصة بالهيل والزعفران",
            description = "خلطة قهوة سعودية أصيلة محمصة طازجة بدرجة شقراء مثالية ومخلوطة بأجود أنواع الهيل الهندي والزعفران الفاخر، عبوة كيلو محكمة الإغلاق لحفظ النكهة.",
            price = 95L,
            category = "أطعمة ومشروبات",
            district = "القارة",
            sellerName = "محمصة دلة الأحساء",
            imageKey = "img_ahsa_dates",
            pinned = false,
            viewsCount = 183L,
            serialNumber = 200148L,
            verifiedSeller = false
        ),

        // === أخرى (2 total) ===
        SeedListingSpec(
            id = "seed_v1_49",
            title = "خيمة ملكية 5×8 مبطنة ضد الماء",
            description = "خيمة رحلات واستراحات فاخرة مقاس 5×8 متر مبطنة بسدو تراثي أنيق وعازل مائي وحراري، كاملة بأعمدتها الحديدية القوية وحبالها وأوتادها بحالة ممتازة.",
            price = 2600L,
            category = "أخرى",
            district = "العيون",
            sellerName = "لوازم رحلات الأحساء",
            imageKey = "img_ahsa_villa",
            pinned = false,
            viewsCount = 169L,
            serialNumber = 200149L,
            verifiedSeller = false
        ),
        SeedListingSpec(
            id = "seed_v1_50",
            title = "دراجة هوائية رياضية احترافية ألمنيوم",
            description = "دراجة هوائية خفيفة الوزن هيكل ألمنيوم مع 21 سرعة وفرامل ديسك أمامية وخلفية ومقعد مريح. استخدام خفيف جداً ومناسبة للطرق والممشى الرياضي.",
            price = 950L,
            category = "أخرى",
            district = "محاسن",
            sellerName = "ماجد الحربي",
            imageKey = "img_ahsa_electronics",
            pinned = false,
            viewsCount = 142L,
            serialNumber = 200150L,
            verifiedSeller = false
        )
    )

    fun toListingList(ownerUid: String = "demo_catalog_owner"): List<Listing> {
        val nowSeconds = System.currentTimeMillis() / 1000L
        return ITEMS.mapIndexed { index, spec ->
            val district = HarajConstants.districtByName(spec.district)
            // First few items show "الآن" / "قبل دقائق" / "قبل ساعة", older items spread smoothly across hours
            val ageSeconds = when (index) {
                0 -> 20L
                1 -> 120L
                2 -> 420L
                3 -> 900L
                4 -> 1800L
                5 -> 3600L
                else -> 3600L + ((index - 5) * 1500L)
            }
            val ts = Timestamp(nowSeconds - ageSeconds, 0)
            Listing(
                id = spec.id,
                userId = ownerUid,
                sellerName = spec.sellerName,
                title = spec.title,
                description = spec.description,
                price = spec.price,
                category = spec.category,
                district = spec.district,
                imageKey = spec.imageKey,
                contactPhone = "",
                serialNumber = spec.serialNumber,
                viewsCount = spec.viewsCount,
                latitude = district.latitude,
                longitude = district.longitude,
                pinned = spec.pinned,
                commissionPledged = true,
                verifiedSeller = spec.verifiedSeller,
                isDemoAd = true,
                status = "active",
                highestBid = 0L,
                repliesCount = 0L,
                createdAt = ts,
                updatedAt = ts
            )
        }
    }
}
