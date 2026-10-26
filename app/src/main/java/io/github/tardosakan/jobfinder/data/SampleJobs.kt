package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.model.Job

/**
 * Made-up jobs for the screen until the API arrives (step 3), and for previews and tests.
 * Ordered by score, high to low, as the Feed is. No real ads or companies.
 */
val sampleJobs: List<Job> =
    listOf(
        Job(
            id = 101,
            title = "Junior Python fejlesztő",
            meta = "Minta Kft. · Budapest · Hybrid",
            score = 9,
            salary = "650 000 – 800 000 Ft"
        ),
        Job(
            id = 102,
            title = "Backend developer (Python, FastAPI)",
            meta = "Példa Zrt. · Budaörs · On-site",
            score = 7,
            salary = "900 000 Ft"
        ),
        Job(
            id = 103,
            title = "Gyakornok – szoftverfejlesztés és tesztautomatizálás, részmunkaidőben is",
            meta = "Kitalált Bt. · Debrecen · Remote",
            score = 5,
            salary = "2 500 Ft / hour"
        ),
        Job(
            id = 104,
            title = "Data analyst",
            meta = "Próba Kft. · Budapest",
            score = 3,
            salary = null
        ),
        Job(
            id = 105,
            title = "IT support specialist",
            meta = "",
            score = 1,
            salary = "500 000 – 600 000 Ft"
        ),
        Job(
            id = 106,
            title = "QA tester",
            meta = "Teszt Kft. · Győr · Hybrid",
            score = 0,
            salary = "550 000 Ft"
        ),
        Job(
            id = 107,
            title = "Senior C# fejlesztő",
            meta = "Minta Kft. · Szeged · On-site",
            score = -2,
            salary = "1 200 000 – 1 500 000 Ft"
        ),
        Job(
            id = 108,
            title = "Értékesítési munkatárs",
            meta = "Példa Zrt. · Pécs",
            score = -5,
            salary = null
        )
    )
