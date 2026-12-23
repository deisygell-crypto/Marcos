package com.example.sm27.data

import com.example.sm27.model.ClubHonors

object ClubHonorsCatalog {
    val byClubId: Map<String, ClubHonors> = mapOf(
        // England
        "mci" to ClubHonors(leagueTitles = 10, uclTitles = 1, uelTitles = 0, domesticCups = 7),
        "ars" to ClubHonors(leagueTitles = 13, uclTitles = 0, uelTitles = 0, domesticCups = 14),
        "liv" to ClubHonors(leagueTitles = 20, uclTitles = 6, uelTitles = 3, domesticCups = 8),
        "che" to ClubHonors(leagueTitles = 6, uclTitles = 2, uelTitles = 2, domesticCups = 8),
        "mun" to ClubHonors(leagueTitles = 20, uclTitles = 3, uelTitles = 1, domesticCups = 13),
        "tot" to ClubHonors(leagueTitles = 2, uclTitles = 0, uelTitles = 2, domesticCups = 8),

        // Spain
        "rma" to ClubHonors(leagueTitles = 36, uclTitles = 15, uelTitles = 2, domesticCups = 20),
        "bar" to ClubHonors(leagueTitles = 28, uclTitles = 5, uelTitles = 0, domesticCups = 32),
        "atm" to ClubHonors(leagueTitles = 11, uclTitles = 0, uelTitles = 3, domesticCups = 10),
        "ath" to ClubHonors(leagueTitles = 8, uclTitles = 0, uelTitles = 0, domesticCups = 24),
        "rso" to ClubHonors(leagueTitles = 2, uclTitles = 0, uelTitles = 0, domesticCups = 3),
        "sev" to ClubHonors(leagueTitles = 1, uclTitles = 0, uelTitles = 7, domesticCups = 5),

        // Italy
        "int" to ClubHonors(leagueTitles = 20, uclTitles = 3, uelTitles = 3, domesticCups = 9),
        "acm" to ClubHonors(leagueTitles = 19, uclTitles = 7, uelTitles = 0, domesticCups = 5),
        "juv" to ClubHonors(leagueTitles = 36, uclTitles = 2, uelTitles = 3, domesticCups = 15),
        "nap" to ClubHonors(leagueTitles = 4, uclTitles = 0, uelTitles = 1, domesticCups = 6),
        "rom" to ClubHonors(leagueTitles = 3, uclTitles = 0, uelTitles = 0, domesticCups = 9),
        "ata" to ClubHonors(leagueTitles = 0, uclTitles = 0, uelTitles = 1, domesticCups = 1),

        // Germany
        "fcb" to ClubHonors(leagueTitles = 34, uclTitles = 6, uelTitles = 1, domesticCups = 20),
        "lev" to ClubHonors(leagueTitles = 1, uclTitles = 0, uelTitles = 1, domesticCups = 2),
        "bvb" to ClubHonors(leagueTitles = 8, uclTitles = 1, uelTitles = 0, domesticCups = 5),
        "rbl" to ClubHonors(leagueTitles = 0, uclTitles = 0, uelTitles = 0, domesticCups = 2),
        "vfb" to ClubHonors(leagueTitles = 5, uclTitles = 0, uelTitles = 0, domesticCups = 3),
        "sge" to ClubHonors(leagueTitles = 1, uclTitles = 0, uelTitles = 2, domesticCups = 5),

        // France
        "psg" to ClubHonors(leagueTitles = 13, uclTitles = 1, uelTitles = 0, domesticCups = 16),
        "asm" to ClubHonors(leagueTitles = 8, uclTitles = 0, uelTitles = 0, domesticCups = 5),
        "om" to ClubHonors(leagueTitles = 9, uclTitles = 1, uelTitles = 0, domesticCups = 10),
        "ol" to ClubHonors(leagueTitles = 7, uclTitles = 0, uelTitles = 0, domesticCups = 5),
        "lil" to ClubHonors(leagueTitles = 4, uclTitles = 0, uelTitles = 0, domesticCups = 6),
        "nic" to ClubHonors(leagueTitles = 4, uclTitles = 0, uelTitles = 0, domesticCups = 3),

        // Iraq
        "shor" to ClubHonors(leagueTitles = 8, uclTitles = 0, uelTitles = 0, domesticCups = 1),
        "quwa" to ClubHonors(leagueTitles = 7, uclTitles = 0, uelTitles = 3, domesticCups = 6),
        "zawr" to ClubHonors(leagueTitles = 14, uclTitles = 0, uelTitles = 0, domesticCups = 16),
        "tala" to ClubHonors(leagueTitles = 5, uclTitles = 0, uelTitles = 0, domesticCups = 2),
        "erbl" to ClubHonors(leagueTitles = 4, uclTitles = 0, uelTitles = 0, domesticCups = 0),
        "mina" to ClubHonors(leagueTitles = 1, uclTitles = 0, uelTitles = 0, domesticCups = 0),

        // Egypt
        "ahly" to ClubHonors(leagueTitles = 44, uclTitles = 12, uelTitles = 1, domesticCups = 39),
        "zama" to ClubHonors(leagueTitles = 14, uclTitles = 5, uelTitles = 2, domesticCups = 28),
        "pyra" to ClubHonors(leagueTitles = 0, uclTitles = 1, uelTitles = 0, domesticCups = 1),
        "masr" to ClubHonors(leagueTitles = 0, uclTitles = 0, uelTitles = 0, domesticCups = 1),

        // Saudi Arabia
        "hil" to ClubHonors(leagueTitles = 19, uclTitles = 4, uelTitles = 0, domesticCups = 11),
        "nas" to ClubHonors(leagueTitles = 9, uclTitles = 0, uelTitles = 0, domesticCups = 6),
        "itt" to ClubHonors(leagueTitles = 10, uclTitles = 2, uelTitles = 0, domesticCups = 10),
        "ahl_sa" to ClubHonors(leagueTitles = 3, uclTitles = 1, uelTitles = 0, domesticCups = 13),
        "shab" to ClubHonors(leagueTitles = 6, uclTitles = 0, uelTitles = 0, domesticCups = 3),

        // Turkey
        "gal" to ClubHonors(leagueTitles = 25, uclTitles = 0, uelTitles = 1, domesticCups = 19),
        "fen" to ClubHonors(leagueTitles = 19, uclTitles = 0, uelTitles = 0, domesticCups = 7),
        "bes" to ClubHonors(leagueTitles = 16, uclTitles = 0, uelTitles = 0, domesticCups = 11),
        "tra" to ClubHonors(leagueTitles = 7, uclTitles = 0, uelTitles = 0, domesticCups = 9),

        // Portugal & Netherlands
        "ben" to ClubHonors(leagueTitles = 38, uclTitles = 2, uelTitles = 0, domesticCups = 26),
        "por" to ClubHonors(leagueTitles = 30, uclTitles = 2, uelTitles = 2, domesticCups = 20),
        "scp" to ClubHonors(leagueTitles = 21, uclTitles = 0, uelTitles = 0, domesticCups = 18),
        "ajx" to ClubHonors(leagueTitles = 36, uclTitles = 4, uelTitles = 1, domesticCups = 20),
        "psv" to ClubHonors(leagueTitles = 26, uclTitles = 1, uelTitles = 1, domesticCups = 11),
        "fey" to ClubHonors(leagueTitles = 16, uclTitles = 1, uelTitles = 2, domesticCups = 14)
    )

    fun honorsFor(clubId: String): ClubHonors = byClubId[clubId] ?: ClubHonors()
}
