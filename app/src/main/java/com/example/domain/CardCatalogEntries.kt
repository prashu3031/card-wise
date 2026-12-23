package com.example.domain

internal object CardCatalogEntries {

    private const val VERIFIED_DATE = "2026-12-18"

    fun buildAll(): List<CardProductSpec> = listOf(
        // 1. Capital One Venture X
        CardProductSpec(
            productId = "capital_one_venture_x",
            issuer = "Capital One",
            productName = "Venture X",
            matchAliases = listOf("venture x", "capital one venture x", "venture x rewards"),
            network = "VISA",
            rewardCurrency = RewardCurrency.MILES,
            rewardProgram = "Capital One Miles",
            artwork = CardArtworkSpec(
                primaryHex = "#152238",
                secondaryHex = "#0B1220",
                accentHex = "#A5B4FC",
                finish = CardFinishStyle.BRUSHED_TITANIUM,
                pattern = CardPatternStyle.DIAGONAL_WEAVE,
                tierLabel = "Visa Infinite"
            ),
            annualFee = 395.0,
            baseRate = 2.0,
            diningRate = 2.0,
            groceryRate = 2.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 10.0,
            gasRate = 2.0,
            shoppingRate = 2.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "vx_portal_hotels_cars",
                    title = "Hotels & Rental Cars via Capital One Travel",
                    shortLabel = "Hotels & Cars (Portal)",
                    categoryBucket = RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS,
                    channel = BookingChannel.ISSUER_PORTAL,
                    rate = 10.0,
                    eligibilityNote = "Must be booked through Capital One Travel portal."
                ),
                RewardEarnRule(
                    id = "vx_portal_flights",
                    title = "Flights & Vacation Rentals via Capital One Travel",
                    shortLabel = "Flights (Portal)",
                    categoryBucket = RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS,
                    channel = BookingChannel.ISSUER_PORTAL,
                    rate = 5.0,
                    eligibilityNote = "Must be booked through Capital One Travel portal."
                ),
                RewardEarnRule(
                    id = "vx_entertainment",
                    title = "Capital One Entertainment Purchases",
                    shortLabel = "CapOne Entertainment",
                    categoryBucket = RewardCategoryBucket.ENTERTAINMENT,
                    channel = BookingChannel.ISSUER_PORTAL,
                    rate = 5.0,
                    eligibilityNote = "Tickets booked via Capital One Entertainment."
                ),
                RewardEarnRule(
                    id = "vx_base",
                    title = "All Other Purchases (incl. Direct Travel, Dining, Grocery, Gas)",
                    shortLabel = "All Other Purchases",
                    categoryBucket = RewardCategoryBucket.BASE,
                    channel = BookingChannel.ANY,
                    rate = 2.0,
                    eligibilityNote = "Unlimited 2X miles on every other eligible purchase."
                )
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Travel Purchase Eraser / Portal (1.0¢)",
            valuationOptions = listOf(
                ValuationOption(
                    id = "vx_travel_eraser",
                    label = "Travel Eraser & Portal",
                    centsPerPoint = 1.0,
                    redemptionType = "Fixed Travel Credit",
                    methodologyNote = "Redeem miles at a fixed 1.0¢/mile to erase eligible travel charges or book Capital One Travel."
                ),
                ValuationOption(
                    id = "vx_transfer",
                    label = "Airline & Hotel Transfers (Est.)",
                    centsPerPoint = 1.7,
                    redemptionType = "Partner Point Transfer",
                    methodologyNote = "Estimated value when transferring 1:1 to partners like Air Canada Aeroplan, Turkish, or Flying Blue.",
                    transferPartners = "Air Canada Aeroplan, Air France/KLM, British Airways, Turkish Airlines, Virgin Red, Wyndham"
                ),
                ValuationOption(
                    id = "vx_cash",
                    label = "Cash Back / Statement Credit",
                    centsPerPoint = 0.5,
                    redemptionType = "Cash Statement Credit",
                    methodologyNote = "Direct cash redemption yields lower value (~0.5¢/mile); travel eraser yields 1.0¢/mile."
                )
            ),
            welcomeBonusSummary = "Verify current sign-up offer terms at account opening; track spend progress in Welcome Bonus Tracker.",
            loungeAccess = "Capital One Lounges & Landings + Priority Pass Select (enrollment required; complimentary entry terms apply).",
            protections = listOf(
                "Primary Auto Rental Collision Damage Waiver",
                "Cell Phone Protection (up to $800/claim, $50 deductible)",
                "Trip Cancellation & Interruption Insurance + Trip Delay Reimbursement",
                "No Foreign Transaction Fees"
            ),
            benefits = listOf(
                ProductBenefitSpec(
                    id = "vx_travel_credit",
                    name = "$300 Annual Capital One Travel Credit",
                    category = "TRAVEL",
                    annualValueUsd = 300.0,
                    frequencyLabel = "Annual",
                    isCashEquivalent = true,
                    isTrackableCredit = true,
                    summary = "Receive up to $300 in statement credits annually for bookings made through Capital One Travel."
                ),
                ProductBenefitSpec(
                    id = "vx_anniversary_miles",
                    name = "10,000 Anniversary Bonus Miles",
                    category = "TRAVEL",
                    annualValueUsd = 100.0,
                    frequencyLabel = "Anniversary",
                    isCashEquivalent = true,
                    isTrackableCredit = true,
                    summary = "10,000 bonus miles awarded every account anniversary ($100 baseline travel value)."
                ),
                ProductBenefitSpec(
                    id = "vx_ge_tsapre",
                    name = "Global Entry or TSA PreCheck Credit",
                    category = "TRAVEL",
                    annualValueUsd = 120.0,
                    frequencyLabel = "Every 4 Years",
                    isCashEquivalent = true,
                    isTrackableCredit = true,
                    summary = "Up to $120 statement credit for Global Entry or TSA PreCheck application fee."
                ),
                ProductBenefitSpec(
                    id = "vx_lounge_access",
                    name = "Capital One Lounge & Priority Pass Select",
                    category = "LOUNGE",
                    annualValueUsd = 0.0,
                    frequencyLabel = "Ongoing",
                    isCashEquivalent = false,
                    isTrackableCredit = false,
                    summary = "Access to Capital One Lounges and participating Priority Pass airport lounges worldwide."
                )
            ),
            officialUrl = "https://www.capitalone.com/credit-cards/venture-x/",
            sourceName = "Capital One Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 2. Capital One Venture
        CardProductSpec(
            productId = "capital_one_venture",
            issuer = "Capital One",
            productName = "Venture Rewards",
            matchAliases = listOf("venture rewards", "capital one venture", "venture"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.MILES,
            rewardProgram = "Capital One Miles",
            artwork = CardArtworkSpec(
                primaryHex = "#1E3A5F",
                secondaryHex = "#0F1E33",
                accentHex = "#93C5FD",
                finish = CardFinishStyle.METALLIC_SAPPHIRE,
                pattern = CardPatternStyle.CONCENTRIC_ARCS,
                tierLabel = "World Elite Mastercard"
            ),
            annualFee = 95.0,
            baseRate = 2.0,
            diningRate = 2.0,
            groceryRate = 2.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 5.0,
            gasRate = 2.0,
            shoppingRate = 2.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "v_portal",
                    title = "Hotels, Vacation Rentals & Rental Cars via Capital One Travel",
                    shortLabel = "Hotels & Cars (Portal)",
                    categoryBucket = RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS,
                    channel = BookingChannel.ISSUER_PORTAL,
                    rate = 5.0,
                    eligibilityNote = "Booked through Capital One Travel portal."
                ),
                RewardEarnRule(
                    id = "v_base",
                    title = "All Other Purchases",
                    shortLabel = "All Other Purchases",
                    categoryBucket = RewardCategoryBucket.BASE,
                    rate = 2.0
                )
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Travel Purchase Eraser (1.0¢)",
            valuationOptions = listOf(
                ValuationOption("v_travel", "Travel Eraser & Portal", 1.0, "Fixed Travel Credit", "1.0¢/mile for eligible travel purchases."),
                ValuationOption("v_transfer", "Transfer Partners (Est.)", 1.7, "Partner Point Transfer", "Estimated 1:1 airline & hotel transfer value.", "Aeroplan, Flying Blue, Turkish, British Airways")
            ),
            welcomeBonusSummary = "Check current sign-up miles bonus in Welcome Bonus Tracker.",
            loungeAccess = "No complimentary lounge membership (Venture X includes Capital One & Priority Pass).",
            protections = listOf("No Foreign Transaction Fees", "Mastercard ID Theft Protection", "Extended Warranty"),
            benefits = listOf(
                ProductBenefitSpec("v_ge", "Global Entry or TSA PreCheck Credit", "TRAVEL", 120.0, "Every 4 Years", true, true, "Up to $120 credit once every 4 years.")
            ),
            officialUrl = "https://www.capitalone.com/credit-cards/venture/",
            sourceName = "Capital One Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 3. Capital One Savor
        CardProductSpec(
            productId = "capital_one_savor",
            issuer = "Capital One",
            productName = "Savor Cash Rewards",
            matchAliases = listOf("savor", "savorone", "savor one", "savor cash"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Capital One Cash Back",
            artwork = CardArtworkSpec(
                primaryHex = "#7C2D12",
                secondaryHex = "#431407",
                accentHex = "#FDBA74",
                finish = CardFinishStyle.GOLD_FOIL,
                pattern = CardPatternStyle.PRISM_SHARD,
                tierLabel = "World Elite Mastercard"
            ),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 3.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 5.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("sav_ent_portal", "Capital One Entertainment", "CapOne Entertainment", RewardCategoryBucket.ENTERTAINMENT, BookingChannel.ISSUER_PORTAL, 8.0, true),
                RewardEarnRule("sav_portal_travel", "Hotels & Rental Cars via CapOne Travel", "Hotels & Cars (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 5.0, true),
                RewardEarnRule("sav_dining", "Dining", "Dining", RewardCategoryBucket.DINING, BookingChannel.ANY, 3.0, true),
                RewardEarnRule("sav_grocery", "Grocery Stores (excl. Walmart & Target)", "Grocery Stores", RewardCategoryBucket.GROCERIES, BookingChannel.ANY, 3.0, true),
                RewardEarnRule("sav_ent", "Entertainment & Popular Streaming", "Entertainment & Streaming", RewardCategoryBucket.ENTERTAINMENT, BookingChannel.DIRECT, 3.0, true),
                RewardEarnRule("sav_base", "All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, BookingChannel.ANY, 1.0, true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Direct Cash Back (1% = 1¢)",
            valuationOptions = listOf(
                ValuationOption("sav_cash", "Cash Back / Statement Credit", 1.0, "Cash Back", "Fixed 1¢ per 1% earned; convertible to miles if paired with Venture card.")
            ),
            welcomeBonusSummary = "No annual fee cash back card for dining, groceries, entertainment, and streaming.",
            loungeAccess = "None.",
            protections = listOf("No Foreign Transaction Fees", "Extended Warranty"),
            benefits = emptyList(),
            officialUrl = "https://www.capitalone.com/credit-cards/savor/",
            sourceName = "Capital One Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 4. Chase Freedom Flex
        CardProductSpec(
            productId = "chase_freedom_flex",
            issuer = "Chase",
            productName = "Freedom Flex",
            matchAliases = listOf("freedom flex", "chase freedom flex", "cff"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Chase Ultimate Rewards (Cash Back)",
            artwork = CardArtworkSpec(
                primaryHex = "#1E40AF",
                secondaryHex = "#0B1F54",
                accentHex = "#60A5FA",
                finish = CardFinishStyle.METALLIC_SAPPHIRE,
                pattern = CardPatternStyle.CONCENTRIC_ARCS,
                tierLabel = "World Elite Mastercard"
            ),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 1.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 5.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "cff_rotating",
                    title = "5% Rotating Quarterly Categories (activated quarterly)",
                    shortLabel = "Quarterly Bonus Cats",
                    categoryBucket = RewardCategoryBucket.ROTATING_QUARTERLY,
                    channel = BookingChannel.ANY,
                    rate = 5.0,
                    isCashbackPercent = true,
                    spendCapAmount = 1500.0,
                    capPeriodLabel = "per quarter combined",
                    eligibilityNote = "Requires quarterly activation; earns 5% on up to $1,500 combined spend each quarter, then 1%."
                ),
                RewardEarnRule(
                    id = "cff_chase_travel",
                    title = "5% Travel Purchased Through Chase Travel",
                    shortLabel = "Chase Travel Portal",
                    categoryBucket = RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS,
                    channel = BookingChannel.ISSUER_PORTAL,
                    rate = 5.0,
                    isCashbackPercent = true,
                    eligibilityNote = "Applies to eligible flights, hotels, and car rentals booked via Chase Travel."
                ),
                RewardEarnRule(
                    id = "cff_dining",
                    title = "3% Dining at Restaurants (incl. Takeout & Delivery)",
                    shortLabel = "Dining",
                    categoryBucket = RewardCategoryBucket.DINING,
                    rate = 3.0,
                    isCashbackPercent = true
                ),
                RewardEarnRule(
                    id = "cff_drugstore",
                    title = "3% Drugstore Purchases",
                    shortLabel = "Drugstores",
                    categoryBucket = RewardCategoryBucket.DRUGSTORES,
                    rate = 3.0,
                    isCashbackPercent = true
                ),
                RewardEarnRule(
                    id = "cff_base",
                    title = "1% Base Rate on All Other Purchases",
                    shortLabel = "All Other Purchases",
                    categoryBucket = RewardCategoryBucket.BASE,
                    rate = 1.0,
                    isCashbackPercent = true,
                    eligibilityNote = "Non-bonus categories, direct travel, and off-quarter grocery/gas earn 1%."
                )
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Back / Statement Credit (1.0¢/pt)",
            valuationOptions = listOf(
                ValuationOption(
                    id = "cff_cash",
                    label = "Cash Back / Direct Deposit",
                    centsPerPoint = 1.0,
                    redemptionType = "Cash Back",
                    methodologyNote = "Earned as Ultimate Rewards points redeemable at 1.0¢/pt for cash back, statement credit, or Chase Travel."
                ),
                ValuationOption(
                    id = "cff_sapphire_pool",
                    label = "Pooled w/ Sapphire Transfer (Est.)",
                    centsPerPoint = 1.75,
                    redemptionType = "Partner Point Transfer",
                    methodologyNote = "Points can be combined into a Sapphire Preferred/Reserve account for airline/hotel partner transfers.",
                    transferPartners = "World of Hyatt, United MileagePlus, Southwest, Air Canada Aeroplan, British Airways"
                )
            ),
            welcomeBonusSummary = "No annual fee rotating 5% category cash back card with 3% dining & drugstores.",
            loungeAccess = "None.",
            protections = listOf(
                "Cell Phone Protection (up to $800/claim, $50 deductible, max 2 claims/12 mo)",
                "Purchase Protection (120 days up to $500/claim)",
                "Extended Warranty Protection",
                "Trip Cancellation / Interruption Insurance"
            ),
            benefits = listOf(
                ProductBenefitSpec(
                    id = "cff_cell_phone",
                    name = "World Elite Cell Phone Protection",
                    category = "PROTECTION",
                    annualValueUsd = 800.0,
                    frequencyLabel = "Per Claim ($1k/yr cap)",
                    isCashEquivalent = false,
                    isTrackableCredit = false,
                    summary = "Covers damage/theft up to $800 per claim ($50 deductible) when monthly wireless bill is paid with Freedom Flex."
                )
            ),
            officialUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/flex",
            sourceName = "Chase Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 5. Chase Freedom Unlimited
        CardProductSpec(
            productId = "chase_freedom_unlimited",
            issuer = "Chase",
            productName = "Freedom Unlimited",
            matchAliases = listOf("freedom unlimited", "chase freedom unlimited", "cfu"),
            network = "VISA",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Chase Ultimate Rewards (Cash Back)",
            artwork = CardArtworkSpec(
                primaryHex = "#1E3A8A",
                secondaryHex = "#0F172A",
                accentHex = "#38BDF8",
                finish = CardFinishStyle.METALLIC_SAPPHIRE,
                pattern = CardPatternStyle.DIAGONAL_WEAVE,
                tierLabel = "Visa"
            ),
            annualFee = 0.0,
            baseRate = 1.5,
            diningRate = 3.0,
            groceryRate = 1.5,
            travelDirectRate = 1.5,
            travelPortalMaxRate = 5.0,
            gasRate = 1.5,
            shoppingRate = 1.5,
            earnRules = listOf(
                RewardEarnRule("cfu_travel", "5% Travel via Chase Travel", "Chase Travel Portal", RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS, BookingChannel.ISSUER_PORTAL, 5.0, true),
                RewardEarnRule("cfu_dining", "3% Dining at Restaurants", "Dining", RewardCategoryBucket.DINING, BookingChannel.ANY, 3.0, true),
                RewardEarnRule("cfu_drug", "3% Drugstores", "Drugstores", RewardCategoryBucket.DRUGSTORES, BookingChannel.ANY, 3.0, true),
                RewardEarnRule("cfu_base", "1.5% Unlimited Cash Back on All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, BookingChannel.ANY, 1.5, true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Back / Statement Credit (1.0¢/pt)",
            valuationOptions = listOf(
                ValuationOption("cfu_cash", "Cash Back", 1.0, "Cash Back", "1.0¢ per point cash redemption."),
                ValuationOption("cfu_sapphire", "Pooled w/ Sapphire (Est.)", 1.75, "Partner Transfer", "Higher upside when combined into Sapphire Preferred/Reserve.", "Hyatt, United, Aeroplan, Southwest")
            ),
            welcomeBonusSummary = "Flat 1.5%+ unlimited cash back card with 3% dining & drugstores.",
            loungeAccess = "None.",
            protections = listOf("Purchase Protection", "Extended Warranty Protection", "Secondary Auto Rental CDW"),
            benefits = emptyList(),
            officialUrl = "https://creditcards.chase.com/cash-back-credit-cards/freedom/unlimited",
            sourceName = "Chase Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 6. Chase Sapphire Preferred
        CardProductSpec(
            productId = "chase_sapphire_preferred",
            issuer = "Chase",
            productName = "Sapphire Preferred",
            matchAliases = listOf("sapphire preferred", "chase sapphire preferred", "csp"),
            network = "VISA",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Chase Ultimate Rewards",
            artwork = CardArtworkSpec(
                primaryHex = "#0F2D6B",
                secondaryHex = "#071636",
                accentHex = "#60A5FA",
                finish = CardFinishStyle.METALLIC_SAPPHIRE,
                pattern = CardPatternStyle.CONCENTRIC_ARCS,
                tierLabel = "Visa Signature"
            ),
            annualFee = 95.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 3.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 5.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("csp_portal", "5X Travel via Chase Travel", "Chase Travel Portal", RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS, BookingChannel.ISSUER_PORTAL, 5.0),
                RewardEarnRule("csp_dining", "3X Dining Worldwide", "Dining", RewardCategoryBucket.DINING, BookingChannel.ANY, 3.0),
                RewardEarnRule("csp_online_grocery", "3X Online Grocery (excl. Target/Walmart/Wholesale)", "Online Grocery", RewardCategoryBucket.GROCERIES, BookingChannel.DIRECT, 3.0, eligibilityNote = "Applies to online grocery purchases; in-store supermarkets earn 1X."),
                RewardEarnRule("csp_streaming", "3X Select Streaming Services", "Select Streaming", RewardCategoryBucket.ENTERTAINMENT, BookingChannel.ANY, 3.0),
                RewardEarnRule("csp_travel", "2X All Other Travel", "Travel (Direct)", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.DIRECT, 2.0),
                RewardEarnRule("csp_base", "1X All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, BookingChannel.ANY, 1.0)
            ),
            defaultValuationCents = 1.25,
            defaultValuationLabel = "Chase Travel Baseline (1.25¢) / Transfer Est.",
            valuationOptions = listOf(
                ValuationOption("csp_cash", "Cash Back / Statement Credit", 1.0, "Cash Back", "Fixed 1.0¢/pt cash back."),
                ValuationOption("csp_portal", "Chase Travel Portal", 1.25, "Portal Redemption", "1.25¢/pt baseline through Chase Travel (or Points Boost rates)."),
                ValuationOption("csp_transfer", "Airline & Hotel Transfers (Est.)", 2.0, "Partner Point Transfer", "Estimated 1:1 transfer value with Hyatt, United, Aeroplan, Air France.", "World of Hyatt, United, Southwest, Aeroplan, Flying Blue, British Airways")
            ),
            welcomeBonusSummary = "Premier mid-tier travel card with 1:1 airline & hotel transfers and $50 annual hotel credit.",
            loungeAccess = "None (Sapphire Reserve includes lounge access).",
            protections = listOf("Primary Auto Rental CDW", "Trip Cancellation/Interruption & Delay", "Baggage Delay Insurance", "No Foreign Transaction Fees"),
            benefits = listOf(
                ProductBenefitSpec("csp_hotel", "$50 Annual Chase Travel Hotel Credit", "TRAVEL", 50.0, "Annual", true, true, "Up to $50 statement credit each account anniversary year on hotel stays booked via Chase Travel."),
                ProductBenefitSpec("csp_anniv", "10% Anniversary Points Bonus", "REWARDS", 25.0, "Annual", false, true, "Earn bonus points equal to 10% of your total purchases made the previous year.")
            ),
            officialUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/preferred",
            sourceName = "Chase Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 7. Chase Sapphire Reserve
        CardProductSpec(
            productId = "chase_sapphire_reserve",
            issuer = "Chase",
            productName = "Sapphire Reserve",
            matchAliases = listOf("sapphire reserve", "chase sapphire reserve", "csr"),
            network = "VISA",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Chase Ultimate Rewards",
            artwork = CardArtworkSpec(
                primaryHex = "#0B132B",
                secondaryHex = "#1C2541",
                accentHex = "#93C5FD",
                finish = CardFinishStyle.SATIN_CARBON,
                pattern = CardPatternStyle.MICRO_GRID,
                tierLabel = "Visa Infinite"
            ),
            annualFee = 550.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 1.0,
            travelDirectRate = 3.0,
            travelPortalMaxRate = 10.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("csr_portal_hotels", "10X Hotels & Car Rentals via Chase Travel", "Hotels & Cars (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 10.0),
                RewardEarnRule("csr_portal_flights", "5X Flights via Chase Travel", "Flights (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_FLIGHTS, BookingChannel.ISSUER_PORTAL, 5.0),
                RewardEarnRule("csr_travel_direct", "3X Other Travel Worldwide (after $300 credit)", "Travel (Direct)", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.DIRECT, 3.0),
                RewardEarnRule("csr_dining", "3X Dining Worldwide (10X via Chase Dining)", "Dining", RewardCategoryBucket.DINING, BookingChannel.ANY, 3.0),
                RewardEarnRule("csr_base", "1X All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, BookingChannel.ANY, 1.0)
            ),
            defaultValuationCents = 1.5,
            defaultValuationLabel = "Chase Travel Baseline (1.5¢)",
            valuationOptions = listOf(
                ValuationOption("csr_cash", "Cash Back", 1.0, "Cash Back", "1.0¢/pt cash redemption."),
                ValuationOption("csr_portal", "Chase Travel Portal", 1.5, "Portal Redemption", "1.5¢/pt baseline value in Chase Travel."),
                ValuationOption("csr_transfer", "Airline & Hotel Transfers (Est.)", 2.0, "Partner Transfer", "1:1 partner transfers with Hyatt, United, Aeroplan, Flying Blue.", "World of Hyatt, United, Aeroplan, British Airways")
            ),
            welcomeBonusSummary = "Flagship travel card with $300 annual travel credit and Chase Sapphire / Priority Pass lounge access.",
            loungeAccess = "Chase Sapphire Lounge by The Club + Priority Pass Select (up to 2 guests).",
            protections = listOf("Primary Auto Rental CDW", "Trip Delay (6+ hrs)", "Emergency Evacuation", "No Foreign Transaction Fees"),
            benefits = listOf(
                ProductBenefitSpec("csr_travel", "$300 Annual Travel Credit", "TRAVEL", 300.0, "Annual", true, true, "Automatic statement credit for the first $300 in travel purchases each account anniversary year."),
                ProductBenefitSpec("csr_ge", "Global Entry / TSA PreCheck / NEXUS Credit", "TRAVEL", 120.0, "Every 4 Years", true, true, "Up to $120 statement credit every 4 years."),
                ProductBenefitSpec("csr_lounge", "Chase Sapphire Lounge & Priority Pass", "LOUNGE", 0.0, "Ongoing", false, false, "Complimentary airport lounge access for cardmember and up to 2 guests.")
            ),
            officialUrl = "https://creditcards.chase.com/rewards-credit-cards/sapphire/reserve",
            sourceName = "Chase Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 8. American Express Hilton Honors (No Annual Fee)
        CardProductSpec(
            productId = "amex_hilton_honors",
            issuer = "American Express",
            productName = "Hilton Honors Card",
            matchAliases = listOf("hilton honors card", "hilton honors", "amex hilton", "american express hilton"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Hilton Honors",
            artwork = CardArtworkSpec(
                primaryHex = "#00579F",
                secondaryHex = "#002B5C",
                accentHex = "#7DD3FC",
                finish = CardFinishStyle.PLATINUM_SILVER,
                pattern = CardPatternStyle.CONCENTRIC_ARCS,
                tierLabel = "American Express"
            ),
            annualFee = 0.0,
            baseRate = 3.0,
            diningRate = 5.0,
            groceryRate = 5.0,
            travelDirectRate = 7.0,
            travelPortalMaxRate = 7.0,
            gasRate = 5.0,
            shoppingRate = 3.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "hh_hilton",
                    title = "7X at Participating Hotels & Resorts in the Hilton Portfolio",
                    shortLabel = "Hilton Hotels & Resorts",
                    categoryBucket = RewardCategoryBucket.HOTELS_BRAND,
                    channel = BookingChannel.DIRECT,
                    rate = 7.0,
                    eligibilityNote = "Eligible charges directly with participating Hilton Portfolio properties."
                ),
                RewardEarnRule(
                    id = "hh_dining",
                    title = "5X at U.S. Restaurants (incl. Takeout & Delivery)",
                    shortLabel = "U.S. Restaurants",
                    categoryBucket = RewardCategoryBucket.DINING,
                    rate = 5.0,
                    eligibilityNote = "Applies to restaurants located in the U.S."
                ),
                RewardEarnRule(
                    id = "hh_grocery",
                    title = "5X at U.S. Supermarkets",
                    shortLabel = "U.S. Supermarkets",
                    categoryBucket = RewardCategoryBucket.GROCERIES,
                    rate = 5.0,
                    eligibilityNote = "Standalone U.S. supermarkets (excludes superstores/warehouse clubs)."
                ),
                RewardEarnRule(
                    id = "hh_gas",
                    title = "5X at U.S. Gas Stations",
                    shortLabel = "U.S. Gas Stations",
                    categoryBucket = RewardCategoryBucket.GAS,
                    rate = 5.0,
                    eligibilityNote = "Applies to gas stations located in the U.S."
                ),
                RewardEarnRule(
                    id = "hh_base",
                    title = "3X on All Other Eligible Purchases",
                    shortLabel = "All Other Purchases",
                    categoryBucket = RewardCategoryBucket.BASE,
                    rate = 3.0
                )
            ),
            defaultValuationCents = 0.5,
            defaultValuationLabel = "Hilton Honors Award Stays (~0.5¢/pt est.)",
            valuationOptions = listOf(
                ValuationOption(
                    id = "hh_stays",
                    label = "Hilton Award Nights (Est.)",
                    centsPerPoint = 0.5,
                    redemptionType = "Hotel Reward Nights",
                    methodologyNote = "Hilton Honors points typically redeem around 0.4¢–0.6¢ per point on standard hotel stays (5th night free for Silver+ elites).",
                    transferPartners = "Hilton Portfolio Hotels & Resorts (5th night free on award stays)"
                ),
                ValuationOption(
                    id = "hh_high",
                    label = "Peak / Luxury Resort Redemptions",
                    centsPerPoint = 0.65,
                    redemptionType = "Luxury Hotel Stays",
                    methodologyNote = "Higher value possible on Waldorf Astoria, Conrad, and LXR standard room awards."
                ),
                ValuationOption(
                    id = "hh_credit",
                    label = "Amazon / Merchandise Checkout",
                    centsPerPoint = 0.25,
                    redemptionType = "Checkout / Cash-Like",
                    methodologyNote = "Pay-with-points checkout usually yields low value (~0.2¢–0.3¢/pt)."
                )
            ),
            welcomeBonusSummary = "No-annual-fee hotel card earning 7X at Hilton, 5X at U.S. dining/supermarkets/gas, 3X elsewhere.",
            loungeAccess = "None.",
            protections = listOf("No Foreign Transaction Fees", "Car Rental Loss & Damage Insurance (Secondary)", "Global Assist Hotline"),
            benefits = listOf(
                ProductBenefitSpec(
                    id = "hh_silver",
                    name = "Complimentary Hilton Honors Silver Status",
                    category = "HOTEL_STATUS",
                    annualValueUsd = 0.0,
                    frequencyLabel = "Ongoing",
                    isCashEquivalent = false,
                    isTrackableCredit = false,
                    summary = "20% bonus points on Hilton stays and 5th standard reward night free."
                )
            ),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 9. Amex Hilton Honors Surpass
        CardProductSpec(
            productId = "amex_hilton_surpass",
            issuer = "American Express",
            productName = "Hilton Honors Surpass",
            matchAliases = listOf("hilton surpass", "hilton honors surpass"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Hilton Honors",
            artwork = CardArtworkSpec(
                primaryHex = "#1E293B",
                secondaryHex = "#0F172A",
                accentHex = "#38BDF8",
                finish = CardFinishStyle.BRUSHED_TITANIUM,
                pattern = CardPatternStyle.DIAGONAL_WEAVE,
                tierLabel = "American Express"
            ),
            annualFee = 150.0,
            baseRate = 3.0,
            diningRate = 6.0,
            groceryRate = 6.0,
            travelDirectRate = 12.0,
            travelPortalMaxRate = 12.0,
            gasRate = 6.0,
            shoppingRate = 4.0,
            earnRules = listOf(
                RewardEarnRule("hhs_hilton", "12X Eligible Hilton Portfolio Purchases", "Hilton Hotels & Resorts", RewardCategoryBucket.HOTELS_BRAND, BookingChannel.DIRECT, 12.0),
                RewardEarnRule("hhs_dining", "6X U.S. Restaurants", "U.S. Restaurants", RewardCategoryBucket.DINING, rate = 6.0),
                RewardEarnRule("hhs_grocery", "6X U.S. Supermarkets", "U.S. Supermarkets", RewardCategoryBucket.GROCERIES, rate = 6.0),
                RewardEarnRule("hhs_gas", "6X U.S. Gas Stations", "U.S. Gas Stations", RewardCategoryBucket.GAS, rate = 6.0),
                RewardEarnRule("hhs_online", "4X U.S. Online Retail Purchases", "U.S. Online Retail", RewardCategoryBucket.SHOPPING, rate = 4.0),
                RewardEarnRule("hhs_base", "3X All Other Eligible Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 3.0)
            ),
            defaultValuationCents = 0.5,
            defaultValuationLabel = "Hilton Honors Award Stays (~0.5¢/pt est.)",
            valuationOptions = listOf(
                ValuationOption("hhs_stay", "Hilton Award Nights (Est.)", 0.5, "Hotel Award Nights", "~0.5¢/pt benchmark on Hilton stays.")
            ),
            welcomeBonusSummary = "Mid-tier Hilton card with Gold Status and up to $200 annual Hilton statement credits ($50/quarter).",
            loungeAccess = "None (National Car Rental Emerald Club Executive status included).",
            protections = listOf("No Foreign Transaction Fees", "Baggage Insurance Plan", "Purchase Protection"),
            benefits = listOf(
                ProductBenefitSpec("hhs_credit", "$200 Annual Hilton Credit ($50/Quarter)", "HOTEL", 200.0, "Quarterly ($50/qtr)", true, true, "Up to $50 back per calendar quarter on eligible Hilton purchases (enrollment/terms apply)."),
                ProductBenefitSpec("hhs_gold", "Complimentary Hilton Honors Gold Status", "HOTEL_STATUS", 0.0, "Ongoing", false, false, "Daily Food & Beverage credit / continental breakfast benefit + 80% bonus points.")
            ),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors-surpass/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 10. Amex Hilton Honors Aspire
        CardProductSpec(
            productId = "amex_hilton_aspire",
            issuer = "American Express",
            productName = "Hilton Honors Aspire",
            matchAliases = listOf("hilton aspire", "hilton honors aspire"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Hilton Honors",
            artwork = CardArtworkSpec(
                primaryHex = "#24173A",
                secondaryHex = "#110B1C",
                accentHex = "#C4B5FD",
                finish = CardFinishStyle.SATIN_CARBON,
                pattern = CardPatternStyle.PRISM_SHARD,
                tierLabel = "American Express"
            ),
            annualFee = 550.0,
            baseRate = 3.0,
            diningRate = 7.0,
            groceryRate = 3.0,
            travelDirectRate = 14.0,
            travelPortalMaxRate = 14.0,
            gasRate = 3.0,
            shoppingRate = 3.0,
            earnRules = listOf(
                RewardEarnRule("hha_hilton", "14X Eligible Hilton Portfolio Purchases", "Hilton Hotels & Resorts", RewardCategoryBucket.HOTELS_BRAND, BookingChannel.DIRECT, 14.0),
                RewardEarnRule("hha_flights", "7X Flights Booked Directly or via AmexTravel", "Flights", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.DIRECT, 7.0),
                RewardEarnRule("hha_dining", "7X U.S. Restaurants", "U.S. Restaurants", RewardCategoryBucket.DINING, rate = 7.0),
                RewardEarnRule("hha_base", "3X All Other Eligible Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 3.0)
            ),
            defaultValuationCents = 0.5,
            defaultValuationLabel = "Hilton Honors Award Stays (~0.5¢/pt est.)",
            valuationOptions = listOf(
                ValuationOption("hha_stay", "Hilton Award Nights (Est.)", 0.5, "Hotel Award Nights", "~0.5¢/pt benchmark on Hilton stays.")
            ),
            welcomeBonusSummary = "Top-tier Hilton card with Diamond Status, Annual Free Night Reward, $400 resort credit, and $200 flight credit.",
            loungeAccess = "CLEAR Plus annual credit ($199).",
            protections = listOf("No Foreign Transaction Fees", "Trip Delay & Cancellation Coverage", "Cell Phone Protection"),
            benefits = listOf(
                ProductBenefitSpec("hha_resort", "$400 Hilton Resort Credit ($200 Semi-Annual)", "HOTEL", 400.0, "Semi-Annual", true, true, "Up to $200 Jan–Jun & $200 Jul–Dec at participating Hilton Resorts."),
                ProductBenefitSpec("hha_flight", "$200 Airline Flight Credit ($50/Quarter)", "TRAVEL", 200.0, "Quarterly ($50/qtr)", true, true, "Up to $50/quarter on flights booked directly or via AmexTravel."),
                ProductBenefitSpec("hha_clear", "CLEAR Plus Credit", "TRAVEL", 199.0, "Annual", true, true, "Up to $199 per calendar year for CLEAR Plus membership.")
            ),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/hilton-honors-aspire/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 11. American Express Gold Card
        CardProductSpec(
            productId = "amex_gold",
            issuer = "American Express",
            productName = "American Express Gold Card",
            matchAliases = listOf("amex gold", "gold card", "american express gold"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Membership Rewards",
            artwork = CardArtworkSpec(
                primaryHex = "#B08432",
                secondaryHex = "#6B4E16",
                accentHex = "#FDE68A",
                finish = CardFinishStyle.GOLD_FOIL,
                pattern = CardPatternStyle.MINIMAL_HAIRLINE,
                tierLabel = "American Express"
            ),
            annualFee = 325.0,
            baseRate = 1.0,
            diningRate = 4.0,
            groceryRate = 4.0,
            travelDirectRate = 3.0,
            travelPortalMaxRate = 3.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "ag_dining",
                    title = "4X Restaurants Worldwide (up to $50,000/yr)",
                    shortLabel = "Restaurants Worldwide",
                    categoryBucket = RewardCategoryBucket.DINING,
                    rate = 4.0,
                    spendCapAmount = 50000.0,
                    capPeriodLabel = "per calendar year",
                    eligibilityNote = "4X on up to $50,000/year at restaurants worldwide, then 1X."
                ),
                RewardEarnRule(
                    id = "ag_grocery",
                    title = "4X U.S. Supermarkets (up to $25,000/yr)",
                    shortLabel = "U.S. Supermarkets",
                    categoryBucket = RewardCategoryBucket.GROCERIES,
                    rate = 4.0,
                    spendCapAmount = 25000.0,
                    capPeriodLabel = "per calendar year",
                    eligibilityNote = "4X on up to $25,000/year at U.S. supermarkets, then 1X."
                ),
                RewardEarnRule("ag_flights", "3X Flights (Direct w/ Airlines or AmexTravel)", "Flights", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.ANY, 3.0),
                RewardEarnRule("ag_hotels", "2X Prepaid Hotels via AmexTravel", "Hotels (AmexTravel)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 2.0),
                RewardEarnRule("ag_base", "1X All Other Eligible Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Amex Travel Flights Baseline (1.0¢) / Transfer Est.",
            valuationOptions = listOf(
                ValuationOption("ag_statement", "Statement Credit Baseline", 0.6, "Statement Credit", "Covering charges yields ~0.6¢/pt."),
                ValuationOption("ag_flights", "Amex Travel Flights", 1.0, "Travel Portal", "1.0¢/pt when booking flights through AmexTravel."),
                ValuationOption("ag_transfer", "Airline Transfer Partners (Est.)", 2.0, "Partner Point Transfer", "Estimated 2.0¢/pt via ANA, Air France/KLM, Delta, Aeroplan, Avios.", "ANA, Air Canada Aeroplan, Delta SkyMiles, Flying Blue, British Airways")
            ),
            welcomeBonusSummary = "Dining & U.S. Supermarkets powerhouse with $424 in annual dining/Uber/Resy/Dunkin' credits (enrollment required).",
            loungeAccess = "No complimentary lounge access (The Hotel Collection credit on 2+ night stays).",
            protections = listOf("No Foreign Transaction Fees", "Baggage Insurance Plan", "Purchase Protection & Extended Warranty"),
            benefits = listOf(
                ProductBenefitSpec("ag_uber", "$120 Uber Cash ($10/mo)", "TRAVEL", 120.0, "Monthly ($10/mo)", true, true, "$10/mo in Uber Cash for U.S. rides/Eats when Gold Card is added to Uber."),
                ProductBenefitSpec("ag_dining", "$120 Annual Dining Credit ($10/mo)", "DINING", 120.0, "Monthly ($10/mo)", true, true, "Up to $10/mo at Grubhub, Five Guys, The Cheesecake Factory, Goldbelly, Wine.com (enrollment req)."),
                ProductBenefitSpec("ag_resy", "$100 Resy Credit ($50 Semi-Annual)", "DINING", 100.0, "Semi-Annual", true, true, "Up to $50 Jan–Jun & Jul–Dec at U.S. Resy restaurants (enrollment req)."),
                ProductBenefitSpec("ag_dunkin", "$84 Dunkin' Credit ($7/mo)", "DINING", 84.0, "Monthly ($7/mo)", true, true, "Up to $7/mo at U.S. Dunkin' locations (enrollment req).")
            ),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/gold-card/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 12. American Express Platinum Card
        CardProductSpec(
            productId = "amex_platinum",
            issuer = "American Express",
            productName = "The Platinum Card",
            matchAliases = listOf("amex platinum", "platinum card", "american express platinum"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Membership Rewards",
            artwork = CardArtworkSpec(
                primaryHex = "#64748B",
                secondaryHex = "#334155",
                accentHex = "#F8FAFC",
                finish = CardFinishStyle.PLATINUM_SILVER,
                pattern = CardPatternStyle.MINIMAL_HAIRLINE,
                tierLabel = "American Express"
            ),
            annualFee = 695.0,
            baseRate = 1.0,
            diningRate = 1.0,
            groceryRate = 1.0,
            travelDirectRate = 5.0,
            travelPortalMaxRate = 5.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("ap_flights", "5X Flights Direct w/ Airlines or AmexTravel (up to $500k/yr)", "Flights", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.ANY, 5.0, spendCapAmount = 500000.0, capPeriodLabel = "per calendar year"),
                RewardEarnRule("ap_hotels", "5X Prepaid Hotels Booked on AmexTravel", "Prepaid Hotels (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 5.0),
                RewardEarnRule("ap_base", "1X All Other Eligible Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Amex Travel Flights (1.0¢) / Transfer Partners Est.",
            valuationOptions = listOf(
                ValuationOption("ap_flights", "Amex Travel Flights", 1.0, "Travel Portal", "1.0¢/pt on flights."),
                ValuationOption("ap_transfer", "Airline Transfer Partners (Est.)", 2.0, "Partner Transfer", "Estimated 2.0¢/pt via airline transfer partners.", "ANA, Delta, Aeroplan, Flying Blue, Singapore KrisFlyer")
            ),
            welcomeBonusSummary = "Premier airport lounge & luxury travel card with $1,500+ in annual credits (enrollment required).",
            loungeAccess = "Amex Global Lounge Collection: Centurion Lounges, Priority Pass Select, Delta Sky Club (10 visits/yr limit; when flying Delta).",
            protections = listOf("Cell Phone Protection", "Trip Cancellation & Delay", "Purchase Protection", "No Foreign Transaction Fees"),
            benefits = listOf(
                ProductBenefitSpec("ap_airline", "$200 Airline Fee Credit", "TRAVEL", 200.0, "Annual", true, true, "Incidental fees on one selected qualifying airline (enrollment req)."),
                ProductBenefitSpec("ap_hotel", "$200 Prepaid Hotel Credit", "TRAVEL", 200.0, "Annual", true, true, "Fine Hotels + Resorts or The Hotel Collection (2+ nights) on AmexTravel."),
                ProductBenefitSpec("ap_uber", "$200 Uber Cash", "TRAVEL", 200.0, "Monthly ($15/mo + $20 Dec)", true, true, "Uber Cash for U.S. rides/Eats."),
                ProductBenefitSpec("ap_digital", "$240 Digital Entertainment Credit ($20/mo)", "ENTERTAINMENT", 240.0, "Monthly", true, true, "Disney+, Hulu, ESPN+, Peacock, NYT, WSJ (enrollment req)."),
                ProductBenefitSpec("ap_clear", "$199 CLEAR Plus Credit", "TRAVEL", 199.0, "Annual", true, true, "Up to $199 per calendar year for CLEAR Plus.")
            ),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/platinum/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 13. Amex Blue Cash Preferred
        CardProductSpec(
            productId = "amex_blue_cash_preferred",
            issuer = "American Express",
            productName = "Blue Cash Preferred",
            matchAliases = listOf("blue cash preferred", "bcp"),
            network = "AMEX",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Blue Cash Rewards Dollars",
            artwork = CardArtworkSpec("#0369A1", "#0C4A6E", "#7DD3FC", CardFinishStyle.METALLIC_SAPPHIRE, CardPatternStyle.CONCENTRIC_ARCS, "American Express"),
            annualFee = 95.0,
            baseRate = 1.0,
            diningRate = 1.0,
            groceryRate = 6.0,
            travelDirectRate = 3.0,
            travelPortalMaxRate = 3.0,
            gasRate = 3.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("bcp_grocery", "6% U.S. Supermarkets (up to $6,000/yr)", "U.S. Supermarkets", RewardCategoryBucket.GROCERIES, rate = 6.0, isCashbackPercent = true, spendCapAmount = 6000.0, capPeriodLabel = "per calendar year"),
                RewardEarnRule("bcp_stream", "6% Select U.S. Streaming Subscriptions", "Select U.S. Streaming", RewardCategoryBucket.ENTERTAINMENT, rate = 6.0, isCashbackPercent = true),
                RewardEarnRule("bcp_transit", "3% Transit (Rideshare, Parking, Tolls, Trains)", "Transit", RewardCategoryBucket.TRANSIT, rate = 3.0, isCashbackPercent = true),
                RewardEarnRule("bcp_gas", "3% U.S. Gas Stations", "U.S. Gas Stations", RewardCategoryBucket.GAS, rate = 3.0, isCashbackPercent = true),
                RewardEarnRule("bcp_base", "1% Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Reward Dollars Statement Credit (1:1)",
            valuationOptions = listOf(ValuationOption("bcp_cash", "Statement Credit", 1.0, "Cash Back", "Redeemable 1:1 as statement credits.")),
            welcomeBonusSummary = "6% U.S. supermarkets (up to $6k/yr) & streaming cash back card ($0 intro first year, then $95).",
            loungeAccess = "None.",
            protections = listOf("Purchase Protection", "Return Protection", "Extended Warranty"),
            benefits = listOf(ProductBenefitSpec("bcp_disney", "$84 Disney Bundle Credit ($7/mo)", "ENTERTAINMENT", 84.0, "Monthly", true, true, "$7/mo back on eligible $9.99+/mo Disney Bundle subscription.")),
            officialUrl = "https://www.americanexpress.com/us/credit-cards/card/blue-cash-preferred/",
            sourceName = "American Express Official Card Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 14. Citi Custom Cash
        CardProductSpec(
            productId = "citi_custom_cash",
            issuer = "Citi",
            productName = "Custom Cash",
            matchAliases = listOf("citi custom cash", "custom cash"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Citi ThankYou Points (Cash Back)",
            artwork = CardArtworkSpec("#0F4C5C", "#082F3A", "#5EEAD4", CardFinishStyle.DEEP_TEAL, CardPatternStyle.PRISM_SHARD, "World Elite Mastercard"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 5.0,
            groceryRate = 5.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 5.0,
            gasRate = 5.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "ccc_top",
                    title = "5% on Top Eligible Spend Category (up to $500/billing cycle)",
                    shortLabel = "Top Eligible Category",
                    categoryBucket = RewardCategoryBucket.TOP_CATEGORY,
                    rate = 5.0,
                    isCashbackPercent = true,
                    spendCapAmount = 500.0,
                    capPeriodLabel = "per billing cycle",
                    eligibilityNote = "Automatically applies to your highest spend category among Restaurants, Gas, Grocery, Select Travel, Transit, Streaming, Drugstores, Home Improvement, Fitness, Live Ent."
                ),
                RewardEarnRule("ccc_base", "1% All Other Purchases (plus 4% extra Citi Travel promo thru terms)", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Back / ThankYou Points (1.0¢)",
            valuationOptions = listOf(
                ValuationOption("ccc_cash", "Cash Back / Direct Deposit", 1.0, "Cash Back", "1.0¢ per ThankYou point for cash back or statement credit."),
                ValuationOption("ccc_strata", "Pooled w/ Strata Premier (Est.)", 1.5, "Partner Transfer", "Unlocks full airline/hotel partner transfers when paired with Citi Strata Premier.", "Choice, JetBlue, Turkish, Singapore KrisFlyer")
            ),
            welcomeBonusSummary = "Automatic 5% back on your top eligible category up to $500/billing cycle, $0 annual fee.",
            loungeAccess = "None.",
            protections = listOf("Mastercard ID Theft Protection"),
            benefits = emptyList(),
            officialUrl = "https://www.citi.com/credit-cards/citi-custom-cash-credit-card",
            sourceName = "Citi Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 15. Citi Double Cash
        CardProductSpec(
            productId = "citi_double_cash",
            issuer = "Citi",
            productName = "Double Cash",
            matchAliases = listOf("citi double cash", "double cash"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Citi ThankYou Points (2% Cash Back)",
            artwork = CardArtworkSpec("#155E75", "#0B3240", "#67E8F9", CardFinishStyle.DEEP_TEAL, CardPatternStyle.CONCENTRIC_ARCS, "Mastercard"),
            annualFee = 0.0,
            baseRate = 2.0,
            diningRate = 2.0,
            groceryRate = 2.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 5.0,
            gasRate = 2.0,
            shoppingRate = 2.0,
            earnRules = listOf(
                RewardEarnRule("cdc_portal", "5% Hotels, Cars & Attractions via Citi Travel", "Citi Travel Portal", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 5.0, true, eligibilityNote = "Additional 3% on top of 2% when booked through Citi Travel."),
                RewardEarnRule("cdc_base", "2% Unlimited Cash Back (1% when you buy + 1% as you pay)", "All Purchases", RewardCategoryBucket.BASE, rate = 2.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Back (1.0¢/pt)",
            valuationOptions = listOf(ValuationOption("cdc_cash", "Cash Back / Statement Credit", 1.0, "Cash Back", "1.0¢ per ThankYou point.")),
            welcomeBonusSummary = "Flat 2% unlimited cash back on every purchase (1% buy + 1% pay).",
            loungeAccess = "None.",
            protections = listOf("Citi Quick Lock", "$0 Liability"),
            benefits = emptyList(),
            officialUrl = "https://www.citi.com/credit-cards/citi-double-cash-credit-card",
            sourceName = "Citi Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 15b. Citi Strata (No Annual Fee)
        CardProductSpec(
            productId = "citi_strata",
            issuer = "Citi",
            productName = "Strata",
            matchAliases = listOf("citi strata", "strata card", "strata"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Citi ThankYou Points",
            artwork = CardArtworkSpec("#1E3A5F", "#0F2942", "#93C5FD", CardFinishStyle.METALLIC_SAPPHIRE, CardPatternStyle.MINIMAL_HAIRLINE, "Mastercard"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 2.0,
            groceryRate = 3.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 5.0,
            gasRate = 3.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("cs_portal", "5X Hotels, Car Rentals & Attractions via Citi Travel", "Hotels & Cars (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 5.0),
                RewardEarnRule("cs_super", "3X Supermarkets", "Supermarkets", RewardCategoryBucket.GROCERIES, rate = 3.0),
                RewardEarnRule("cs_gas", "3X Gas & EV Charging Stations", "Gas & EV Charging", RewardCategoryBucket.GAS, rate = 3.0),
                RewardEarnRule("cs_dining", "2X Dining", "Dining", RewardCategoryBucket.DINING, rate = 2.0),
                RewardEarnRule("cs_base", "1X All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Statement/Travel Baseline (1.0¢)",
            valuationOptions = listOf(
                ValuationOption("cs_cash", "Cash Back / Citi Travel", 1.0, "Cash / Portal", "1.0¢/pt baseline.")
            ),
            welcomeBonusSummary = "No-annual-fee ThankYou Points card for everyday supermarkets, gas/EV, and dining.",
            loungeAccess = "None.",
            protections = listOf("Purchase Protection", "Mastercard ID Theft Protection"),
            benefits = emptyList(),
            officialUrl = "https://www.citi.com/credit-cards/citi-strata-credit-card",
            sourceName = "Citi Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 16. Citi Strata Premier
        CardProductSpec(
            productId = "citi_strata_premier",
            issuer = "Citi",
            productName = "Strata Premier",
            matchAliases = listOf("strata premier", "citi strata premier", "premier"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Citi ThankYou Points",
            artwork = CardArtworkSpec("#0E7490", "#083344", "#A5F3FC", CardFinishStyle.DEEP_TEAL, CardPatternStyle.DIAGONAL_WEAVE, "World Elite Mastercard"),
            annualFee = 95.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 3.0,
            travelDirectRate = 3.0,
            travelPortalMaxRate = 10.0,
            gasRate = 3.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("csp_portal", "10X Hotels, Car Rentals & Attractions via Citi Travel", "Hotels & Cars (Portal)", RewardCategoryBucket.TRAVEL_PORTAL_HOTELS_CARS, BookingChannel.ISSUER_PORTAL, 10.0),
                RewardEarnRule("csp_dining", "3X Restaurants", "Restaurants", RewardCategoryBucket.DINING, rate = 3.0),
                RewardEarnRule("csp_super", "3X Supermarkets", "Supermarkets", RewardCategoryBucket.GROCERIES, rate = 3.0),
                RewardEarnRule("csp_gas", "3X Gas & EV Charging Stations", "Gas & EV Charging", RewardCategoryBucket.GAS, rate = 3.0),
                RewardEarnRule("csp_travel", "3X Air Travel & Other Hotels", "Air Travel & Hotels", RewardCategoryBucket.TRAVEL_GENERAL, BookingChannel.DIRECT, 3.0),
                RewardEarnRule("csp_base", "1X All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Statement/Travel Baseline (1.0¢) / Transfers Est.",
            valuationOptions = listOf(
                ValuationOption("csp_cash", "Cash Back / Citi Travel", 1.0, "Cash / Portal", "1.0¢/pt baseline."),
                ValuationOption("csp_xfer", "Partner Transfers (Est.)", 1.6, "Partner Transfer", "Transfers to Choice (1:2), Avianca, Turkish, Flying Blue.", "Choice Hotels, Turkish, Air France/KLM, Singapore Airlines, JetBlue")
            ),
            welcomeBonusSummary = "Broad 3X everyday multiplier card (dining, groceries, gas/EV, flights & hotels) with $100 annual hotel benefit.",
            loungeAccess = "None.",
            protections = listOf("No Foreign Transaction Fees", "Trip Delay & Cancellation Coverage", "Mastercard World Elite Benefits"),
            benefits = listOf(ProductBenefitSpec("csp_hotel100", "$100 Annual Hotel Savings Benefit", "HOTEL", 100.0, "Annual", true, true, "$100 off a single hotel stay of $500+ booked through Citi Travel once per calendar year.")),
            officialUrl = "https://www.citi.com/credit-cards/citi-strata-premier-credit-card",
            sourceName = "Citi Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 17. Discover it Cash Back
        CardProductSpec(
            productId = "discover_it_cash_back",
            issuer = "Discover",
            productName = "Discover it Cash Back",
            matchAliases = listOf("discover it", "discover it cash back"),
            network = "DISCOVER",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Cashback Bonus",
            artwork = CardArtworkSpec("#9A3412", "#431407", "#FDBA74", CardFinishStyle.CRIMSON_SATIN, CardPatternStyle.PRISM_SHARD, "Discover it"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 1.0,
            groceryRate = 1.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 1.0,
            gasRate = 1.0,
            shoppingRate = 5.0,
            earnRules = listOf(
                RewardEarnRule(
                    id = "dit_qtr",
                    title = "5% Rotating Quarterly Categories (up to $1,500/qtr upon activation)",
                    shortLabel = "Quarterly Bonus Cats",
                    categoryBucket = RewardCategoryBucket.ROTATING_QUARTERLY,
                    rate = 5.0,
                    isCashbackPercent = true,
                    spendCapAmount = 1500.0,
                    capPeriodLabel = "per quarter combined",
                    eligibilityNote = "Must activate quarterly categories; categories vary each quarter (e.g., grocery, restaurants, Amazon, gas)."
                ),
                RewardEarnRule("dit_base", "1% Unlimited Cash Back on All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Direct Cash Back (1:1)",
            valuationOptions = listOf(ValuationOption("dit_cash", "Cash Back / Bank Deposit", 1.0, "Cash Back", "Redeemable for any amount at 1:1 dollar value.")),
            welcomeBonusSummary = "Cashback Match: Discover matches all cashback earned at the end of your first year.",
            loungeAccess = "None.",
            protections = listOf("No Foreign Transaction Fees", "Free Social Security Number Alerts", "Freeze It Switch"),
            benefits = emptyList(),
            officialUrl = "https://www.discover.com/credit-cards/cash-back/it-card.html",
            sourceName = "Discover Official Product Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 18. Wells Fargo Autograph
        CardProductSpec(
            productId = "wells_fargo_autograph",
            issuer = "Wells Fargo",
            productName = "Autograph",
            matchAliases = listOf("autograph", "wells fargo autograph"),
            network = "VISA",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Wells Fargo Rewards",
            artwork = CardArtworkSpec("#881337", "#4C0519", "#FDA4AF", CardFinishStyle.CRIMSON_SATIN, CardPatternStyle.DIAGONAL_WEAVE, "Visa Signature"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 1.0,
            travelDirectRate = 3.0,
            travelPortalMaxRate = 3.0,
            gasRate = 3.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("wfa_dining", "3X Restaurants", "Restaurants", RewardCategoryBucket.DINING, rate = 3.0),
                RewardEarnRule("wfa_travel", "3X Travel (Airlines, Hotels, Car Rentals, Cruises)", "Travel", RewardCategoryBucket.TRAVEL_GENERAL, rate = 3.0),
                RewardEarnRule("wfa_gas", "3X Gas Stations & EV Charging", "Gas & EV", RewardCategoryBucket.GAS, rate = 3.0),
                RewardEarnRule("wfa_transit", "3X Transit, Streaming & Phone Plans", "Transit / Streaming / Phone", RewardCategoryBucket.TRANSIT, rate = 3.0),
                RewardEarnRule("wfa_base", "1X All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Redemption Baseline (1.0¢)",
            valuationOptions = listOf(
                ValuationOption("wfa_cash", "Cash Redemption", 1.0, "Cash Back", "1.0¢ per point."),
                ValuationOption("wfa_xfer", "Partner Transfers (Est.)", 1.5, "Partner Transfer", "Transfers to Choice Hotels, British Airways, Flying Blue, Avianca.", "Choice, Avios, Air France/KLM, Avianca")
            ),
            welcomeBonusSummary = "No-annual-fee 3X card across travel, dining, gas, transit, streaming, and phone plans.",
            loungeAccess = "None.",
            protections = listOf("Cell Phone Protection (up to $600/claim, $25 deductible)", "No Foreign Transaction Fees", "Auto Rental CDW"),
            benefits = listOf(ProductBenefitSpec("wfa_cell", "Cell Phone Protection ($600/claim)", "PROTECTION", 600.0, "Per Claim", false, false, "Covers damage/theft when monthly phone bill is paid with Autograph.")),
            officialUrl = "https://creditcards.wellsfargo.com/autograph-visa-credit-card/",
            sourceName = "Wells Fargo Official Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 19. Wells Fargo Active Cash
        CardProductSpec(
            productId = "wells_fargo_active_cash",
            issuer = "Wells Fargo",
            productName = "Active Cash",
            matchAliases = listOf("active cash", "wells fargo active cash"),
            network = "VISA",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Wells Fargo Cash Rewards",
            artwork = CardArtworkSpec("#991B1B", "#450A0A", "#FCA5A5", CardFinishStyle.CRIMSON_SATIN, CardPatternStyle.MINIMAL_HAIRLINE, "Visa Signature"),
            annualFee = 0.0,
            baseRate = 2.0,
            diningRate = 2.0,
            groceryRate = 2.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 2.0,
            gasRate = 2.0,
            shoppingRate = 2.0,
            earnRules = listOf(
                RewardEarnRule("wfac_base", "Unlimited 2% Cash Rewards on Purchases", "All Purchases", RewardCategoryBucket.BASE, rate = 2.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Cash Rewards (1:1)",
            valuationOptions = listOf(ValuationOption("wfac_cash", "Cash Redemption", 1.0, "Cash Back", "Redeemable 1:1 for cash back or statement credits.")),
            welcomeBonusSummary = "Flat unlimited 2% cash rewards card with $0 annual fee and cell phone protection.",
            loungeAccess = "None.",
            protections = listOf("Cell Phone Protection (up to $600/claim, $25 deductible)", "Visa Signature Concierge"),
            benefits = emptyList(),
            officialUrl = "https://creditcards.wellsfargo.com/active-cash-credit-card/",
            sourceName = "Wells Fargo Official Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 20. Bank of America Customized Cash Rewards
        CardProductSpec(
            productId = "boa_customized_cash",
            issuer = "Bank of America",
            productName = "Customized Cash Rewards",
            matchAliases = listOf("customized cash", "bank of america customized cash", "cash rewards"),
            network = "VISA",
            rewardCurrency = RewardCurrency.CASHBACK,
            rewardProgram = "Bank of America Cash Back",
            artwork = CardArtworkSpec("#B91C1C", "#450A0A", "#FCA5A5", CardFinishStyle.CRIMSON_SATIN, CardPatternStyle.MICRO_GRID, "Visa"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 2.0,
            travelDirectRate = 1.0,
            travelPortalMaxRate = 1.0,
            gasRate = 1.0,
            shoppingRate = 3.0,
            earnRules = listOf(
                RewardEarnRule("boa_choice", "3% Category of Choice (Online Shopping, Dining, Travel, Gas, Drugstores, Home Improvement)", "3% Choice Category", RewardCategoryBucket.SHOPPING, rate = 3.0, isCashbackPercent = true, spendCapAmount = 2500.0, capPeriodLabel = "per quarter combined w/ 2%"),
                RewardEarnRule("boa_grocery", "2% Grocery Stores & Wholesale Clubs", "Grocery & Wholesale", RewardCategoryBucket.GROCERIES, rate = 2.0, isCashbackPercent = true, spendCapAmount = 2500.0, capPeriodLabel = "per quarter combined w/ 3%"),
                RewardEarnRule("boa_base", "1% All Other Purchases", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0, isCashbackPercent = true)
            ),
            defaultValuationCents = 1.0,
            defaultValuationLabel = "Direct Cash Back (1:1)",
            valuationOptions = listOf(ValuationOption("boa_cash", "Cash Back", 1.0, "Cash Back", "Higher Preferred Rewards boost (25%–75%) if eligible.")),
            welcomeBonusSummary = "Flexible 3% choice category + 2% grocery & wholesale clubs up to $2,500 combined/quarter.",
            loungeAccess = "None.",
            protections = listOf("Zero Liability", "Overdraft Protection eligible"),
            benefits = emptyList(),
            officialUrl = "https://www.bankofamerica.com/credit-cards/products/cash-back-credit-card/",
            sourceName = "Bank of America Official Terms",
            lastVerifiedDate = VERIFIED_DATE
        ),

        // 21. Bilt Mastercard
        CardProductSpec(
            productId = "bilt_mastercard",
            issuer = "Wells Fargo",
            productName = "Bilt Mastercard",
            matchAliases = listOf("bilt", "bilt mastercard", "bilt rewards"),
            network = "MASTERCARD",
            rewardCurrency = RewardCurrency.POINTS,
            rewardProgram = "Bilt Rewards",
            artwork = CardArtworkSpec("#18181B", "#09090B", "#E4E4E7", CardFinishStyle.SATIN_CARBON, CardPatternStyle.MINIMAL_HAIRLINE, "World Elite Mastercard"),
            annualFee = 0.0,
            baseRate = 1.0,
            diningRate = 3.0,
            groceryRate = 1.0,
            travelDirectRate = 2.0,
            travelPortalMaxRate = 2.0,
            gasRate = 1.0,
            shoppingRate = 1.0,
            earnRules = listOf(
                RewardEarnRule("bilt_dining", "3X Dining", "Dining", RewardCategoryBucket.DINING, rate = 3.0),
                RewardEarnRule("bilt_travel", "2X Travel (Airlines, Hotels, Car Rentals)", "Travel", RewardCategoryBucket.TRAVEL_GENERAL, rate = 2.0),
                RewardEarnRule("bilt_rent", "1X Rent Payments w/o Transaction Fees (up to 100k pts/yr)", "Rent Payments", RewardCategoryBucket.RENT, rate = 1.0, spendCapAmount = 100000.0, capPeriodLabel = "pts/yr; requires 5 tx/statement"),
                RewardEarnRule("bilt_base", "1X Other Purchases (Double on Rent Day 1st of month up to 1k bonus pts)", "All Other Purchases", RewardCategoryBucket.BASE, rate = 1.0)
            ),
            defaultValuationCents = 1.25,
            defaultValuationLabel = "Bilt Travel Portal (1.25¢) / Transfers Est.",
            valuationOptions = listOf(
                ValuationOption("bilt_portal", "Bilt Travel Portal", 1.25, "Travel Portal", "1.25¢/pt in Bilt Travel."),
                ValuationOption("bilt_xfer", "Partner Transfers (Est.)", 2.0, "Partner Transfer", "1:1 transfers to Hyatt, Alaska, United, American/partners.", "World of Hyatt, Alaska Mileage Plan, United, Aeroplan")
            ),
            welcomeBonusSummary = "No-annual-fee rent & dining rewards card with 1:1 airline & Hyatt transfers (min 5 purchases/statement).",
            loungeAccess = "None.",
            protections = listOf("Cell Phone Protection (up to $800/claim)", "Primary Auto Rental CDW", "No Foreign Transaction Fees"),
            benefits = emptyList(),
            officialUrl = "https://www.biltrewards.com/card",
            sourceName = "Bilt Rewards Official Terms",
            lastVerifiedDate = VERIFIED_DATE
        )
    )
}
