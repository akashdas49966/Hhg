package com.example.data

object SampleRetailDataset {

    private data class SeedRow(
        val id: String,
        val date: String,
        val region: String,
        val category: String,
        val product: String,
        val units: Int,
        val unitPrice: Int,
        val revenue: Int,
        val cost: Int,
        val segment: String,
        val rating: String?
    )

    // Exact 60-row Global_Retail_Sales_2026 dataset:
    // Region totals: Dhaka=153,385 | Chattogram=68,429 | Sylhet=29,687 | Rajshahi=23,835 | Khulna=19,990
    // Grand Revenue=295,326 | Mean=4,922.10 | Min=1,425 | Max=16,120 | Quality=99/100 (2 missing ratings)
    private val seeds = listOf(
        // Dhaka (26 rows, sum = 153,385)
        SeedRow("ORD-2601", "2026-01-04", "Dhaka", "Electronics", "ProBook Laptop 14", 26, 620, 16120, 11180, "Enterprise", "4.9"),
        SeedRow("ORD-2602", "2026-01-08", "Dhaka", "Electronics", "UltraWide Monitor 34", 18, 490, 8820, 5640, "Enterprise", "4.8"),
        SeedRow("ORD-2603", "2026-01-12", "Dhaka", "Electronics", "SmartHub Router AX", 34, 175, 5950, 3570, "SMB", "4.7"),
        SeedRow("ORD-2604", "2026-01-15", "Dhaka", "Home & Living", "ErgoMesh Chair Pro", 22, 310, 6820, 4290, "Enterprise", "4.8"),
        SeedRow("ORD-2605", "2026-01-19", "Dhaka", "Apparel", "Merino Travel Blazer", 28, 185, 5180, 3020, "Consumer", "4.6"),
        SeedRow("ORD-2606", "2026-01-23", "Dhaka", "Electronics", "NoiseCancel ANC Buds", 42, 145, 6090, 3650, "Consumer", "4.9"),
        SeedRow("ORD-2607", "2026-01-27", "Dhaka", "Accessories", "Thunderbolt Dock 11", 25, 220, 5500, 3410, "Enterprise", "4.7"),
        SeedRow("ORD-2608", "2026-02-02", "Dhaka", "Home & Living", "Standing Desk Dual", 14, 540, 7560, 4980, "Enterprise", "4.9"),
        SeedRow("ORD-2609", "2026-02-05", "Dhaka", "Apparel", "Performance Chino", 45, 95, 4275, 2510, "Consumer", "4.5"),
        SeedRow("ORD-2610", "2026-02-09", "Dhaka", "Electronics", "4K Webcam Studio", 30, 165, 4950, 2970, "SMB", "4.7"),
        SeedRow("ORD-2611", "2026-02-14", "Dhaka", "Accessories", "Mechanical Key Pro", 36, 140, 5040, 2990, "SMB", "4.8"),
        SeedRow("ORD-2612", "2026-02-18", "Dhaka", "Electronics", "ProBook Laptop 14", 19, 620, 11780, 7980, "Enterprise", "4.9"),
        SeedRow("ORD-2613", "2026-02-22", "Dhaka", "Home & Living", "AirPurifier HEPA+", 21, 280, 5880, 3720, "Consumer", "4.6"),
        SeedRow("ORD-2614", "2026-02-26", "Dhaka", "Apparel", "AllWeather Trench", 24, 210, 5040, 3120, "Consumer", "4.7"),
        SeedRow("ORD-2615", "2026-03-03", "Dhaka", "Accessories", "NVMe Portable 2TB", 32, 175, 5600, 3490, "SMB", "4.8"),
        SeedRow("ORD-2616", "2026-03-07", "Dhaka", "Electronics", "Tablet Slate 11", 16, 460, 7360, 4880, "Enterprise", "4.7"),
        SeedRow("ORD-2617", "2026-03-11", "Dhaka", "Home & Living", "Smart LED Lamp Bar", 48, 85, 4080, 2340, "Consumer", "4.5"),
        SeedRow("ORD-2618", "2026-03-15", "Dhaka", "Apparel", "TechWeave Hoodie", 35, 115, 4025, 2380, "Consumer", "4.6"),
        SeedRow("ORD-2619", "2026-03-19", "Dhaka", "Electronics", "UltraWide Monitor 34", 12, 490, 5880, 3840, "Enterprise", "4.8"),
        SeedRow("ORD-2620", "2026-03-24", "Dhaka", "Accessories", "GaN Charger 140W", 58, 75, 4350, 2520, "SMB", "4.7"),
        SeedRow("ORD-2621", "2026-03-28", "Dhaka", "Home & Living", "ErgoMesh Chair Pro", 15, 310, 4650, 2940, "SMB", null),
        SeedRow("ORD-2622", "2026-04-02", "Dhaka", "Electronics", "SmartHub Router AX", 24, 175, 4200, 2560, "SMB", "4.6"),
        SeedRow("ORD-2623", "2026-04-06", "Dhaka", "Accessories", "Laptop Sleeve Carbon", 50, 68, 3400, 1980, "Consumer", "4.4"),
        SeedRow("ORD-2624", "2026-04-10", "Dhaka", "Apparel", "Merino Travel Blazer", 20, 185, 3700, 2210, "Consumer", "4.7"),
        SeedRow("ORD-2625", "2026-04-14", "Dhaka", "Electronics", "NoiseCancel ANC Buds", 29, 145, 4205, 2515, "Consumer", "4.8"),
        SeedRow("ORD-2626", "2026-04-18", "Dhaka", "Home & Living", "Espresso Barista Mini", 13, 225, 2930, 1810, "Consumer", "4.6"),

        // Chattogram (14 rows, sum = 68,429)
        SeedRow("ORD-2627", "2026-04-21", "Chattogram", "Electronics", "ProBook Laptop 14", 14, 620, 8680, 5920, "Enterprise", "4.9"),
        SeedRow("ORD-2628", "2026-04-25", "Chattogram", "Home & Living", "Standing Desk Dual", 11, 540, 5940, 3890, "Enterprise", "4.8"),
        SeedRow("ORD-2629", "2026-04-29", "Chattogram", "Electronics", "Tablet Slate 11", 13, 460, 5980, 3910, "Enterprise", "4.7"),
        SeedRow("ORD-2630", "2026-05-02", "Chattogram", "Accessories", "Thunderbolt Dock 11", 23, 220, 5060, 3140, "SMB", "4.7"),
        SeedRow("ORD-2631", "2026-05-05", "Chattogram", "Apparel", "AllWeather Trench", 22, 210, 4620, 2860, "Consumer", "4.6"),
        SeedRow("ORD-2632", "2026-05-08", "Chattogram", "Electronics", "4K Webcam Studio", 26, 165, 4290, 2580, "SMB", "4.7"),
        SeedRow("ORD-2633", "2026-05-11", "Chattogram", "Home & Living", "AirPurifier HEPA+", 18, 280, 5040, 3180, "Consumer", "4.8"),
        SeedRow("ORD-2634", "2026-05-14", "Chattogram", "Accessories", "NVMe Portable 2TB", 25, 175, 4375, 2710, "SMB", "4.8"),
        SeedRow("ORD-2635", "2026-05-17", "Chattogram", "Electronics", "NoiseCancel ANC Buds", 31, 145, 4495, 2690, "Consumer", "4.7"),
        SeedRow("ORD-2636", "2026-05-20", "Chattogram", "Apparel", "Performance Chino", 34, 95, 3230, 1910, "Consumer", "4.4"),
        SeedRow("ORD-2637", "2026-05-23", "Chattogram", "Accessories", "Mechanical Key Pro", 28, 140, 3920, 2340, "SMB", "4.8"),
        SeedRow("ORD-2638", "2026-05-26", "Chattogram", "Home & Living", "ErgoMesh Chair Pro", 16, 310, 4960, 3120, "Enterprise", "4.7"),
        SeedRow("ORD-2639", "2026-05-29", "Chattogram", "Electronics", "SmartHub Router AX", 23, 175, 4025, 2410, "SMB", null),
        SeedRow("ORD-2640", "2026-06-01", "Chattogram", "Accessories", "GaN Charger 140W", 51, 75, 3814, 2240, "Consumer", "4.6"),

        // Sylhet (8 rows, sum = 29,687)
        SeedRow("ORD-2641", "2026-06-03", "Sylhet", "Electronics", "UltraWide Monitor 34", 10, 490, 4900, 3180, "Enterprise", "4.8"),
        SeedRow("ORD-2642", "2026-06-05", "Sylhet", "Home & Living", "ErgoMesh Chair Pro", 14, 310, 4340, 2730, "SMB", "4.7"),
        SeedRow("ORD-2643", "2026-06-07", "Sylhet", "Apparel", "Merino Travel Blazer", 21, 185, 3885, 2320, "Consumer", "4.6"),
        SeedRow("ORD-2644", "2026-06-09", "Sylhet", "Electronics", "4K Webcam Studio", 22, 165, 3630, 2190, "SMB", "4.7"),
        SeedRow("ORD-2645", "2026-06-11", "Sylhet", "Accessories", "NVMe Portable 2TB", 20, 175, 3500, 2140, "SMB", "4.8"),
        SeedRow("ORD-2646", "2026-06-13", "Sylhet", "Home & Living", "Smart LED Lamp Bar", 38, 85, 3230, 1880, "Consumer", "4.5"),
        SeedRow("ORD-2647", "2026-06-15", "Sylhet", "Apparel", "TechWeave Hoodie", 29, 115, 3335, 1980, "Consumer", "4.6"),
        SeedRow("ORD-2648", "2026-06-17", "Sylhet", "Accessories", "Laptop Sleeve Carbon", 42, 68, 2867, 1690, "Consumer", "4.3"),

        // Rajshahi (7 rows, sum = 23,835)
        SeedRow("ORD-2649", "2026-06-18", "Rajshahi", "Electronics", "Tablet Slate 11", 9, 460, 4140, 2690, "Enterprise", "4.7"),
        SeedRow("ORD-2650", "2026-06-19", "Rajshahi", "Home & Living", "AirPurifier HEPA+", 15, 280, 4200, 2660, "Consumer", "4.6"),
        SeedRow("ORD-2651", "2026-06-20", "Rajshahi", "Accessories", "Mechanical Key Pro", 24, 140, 3360, 1990, "SMB", "4.7"),
        SeedRow("ORD-2652", "2026-06-21", "Rajshahi", "Apparel", "AllWeather Trench", 18, 210, 3780, 2310, "Consumer", "4.6"),
        SeedRow("ORD-2653", "2026-06-22", "Rajshahi", "Electronics", "SmartHub Router AX", 19, 175, 3325, 2010, "SMB", "4.5"),
        SeedRow("ORD-2654", "2026-06-23", "Rajshahi", "Accessories", "GaN Charger 140W", 41, 75, 3075, 1790, "Consumer", "4.4"),
        SeedRow("ORD-2655", "2026-06-24", "Rajshahi", "Apparel", "Performance Chino", 21, 95, 1955, 1140, "Consumer", "4.2"),

        // Khulna (5 rows, sum = 19,990)
        SeedRow("ORD-2656", "2026-06-25", "Khulna", "Electronics", "ProBook Laptop 14", 8, 620, 4960, 3340, "Enterprise", "4.9"),
        SeedRow("ORD-2657", "2026-06-26", "Khulna", "Home & Living", "Standing Desk Dual", 9, 540, 4860, 3190, "Enterprise", "4.8"),
        SeedRow("ORD-2658", "2026-06-27", "Khulna", "Accessories", "Thunderbolt Dock 11", 19, 220, 4180, 2590, "SMB", "4.7"),
        SeedRow("ORD-2659", "2026-06-28", "Khulna", "Electronics", "NoiseCancel ANC Buds", 31, 145, 4565, 2720, "Consumer", "4.8"),
        SeedRow("ORD-2660", "2026-06-29", "Khulna", "Accessories", "Laptop Sleeve Carbon", 21, 68, 1425, 825, "Consumer", "4.4")
    )

    fun create(): Dataset {
        val columns = listOf(
            "OrderID", "OrderDate", "Region", "Category", "Product",
            "Units", "UnitPrice", "Revenue", "Cost", "Segment", "Rating"
        )
        val rows = seeds.map { s ->
            linkedMapOf(
                "OrderID" to s.id,
                "OrderDate" to s.date,
                "Region" to s.region,
                "Category" to s.category,
                "Product" to s.product,
                "Units" to s.units.toString(),
                "UnitPrice" to s.unitPrice.toString(),
                "Revenue" to s.revenue.toString(),
                "Cost" to s.cost.toString(),
                "Segment" to s.segment,
                "Rating" to s.rating
            )
        }
        return DatasetParser.buildDataset(
            name = "Global_Retail_Sales_2026",
            subtitle = "DataForge Studio BI Team · 60 rows · 11 columns · Sample Dataset",
            columns = columns,
            rows = rows,
            isSample = true
        )
    }
}
