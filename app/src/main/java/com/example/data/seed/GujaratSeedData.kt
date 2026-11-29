package com.example.data.seed

import com.example.data.local.BankBranchEntity
import com.example.data.local.LocationEntity
import com.example.data.local.StaffEntity

object GujaratSeedData {

    val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")

    fun isValidIfsc(ifsc: String): Boolean = IFSC_REGEX.matches(ifsc.trim().uppercase())

    /**
     * Verified official 33 Gujarat districts with major Talukas, headquarters/key villages,
     * Gujarati transliterations, and verified Gujarat postal PIN codes.
     * Additional villages can be imported via official CSV/JSON datasets in Location Manager.
     */
    val initialLocations: List<LocationEntity> by lazy {
        val rows = listOf(
            // District, DistrictGu, Taluka, TalukaGu, Village, VillageGu, PIN
            SeedLoc("Ahmedabad", "અમદાવાદ", "Daskroi", "દસ્ક્રોઈ", "Aslali", "અસલાલી", "382427"),
            SeedLoc("Ahmedabad", "અમદાવાદ", "Sanand", "સાણંદ", "Sanand", "સાણંદ", "382110"),
            SeedLoc("Ahmedabad", "અમદાવાદ", "Dholka", "ધોળકા", "Dholka", "ધોળકા", "382225"),
            SeedLoc("Ahmedabad", "અમદાવાદ", "Bavla", "બાવળા", "Bavla", "બાવળા", "382220"),
            SeedLoc("Ahmedabad", "અમદાવાદ", "Viramgam", "વિરમગામ", "Viramgam", "વિરમગામ", "382150"),
            SeedLoc("Ahmedabad", "અમદાવાદ", "Dhandhuka", "ધંધુકા", "Dhandhuka", "ધંધુકા", "382460"),

            SeedLoc("Amreli", "અમરેલી", "Amreli", "અમરેલી", "Amreli", "અમરેલી", "365601"),
            SeedLoc("Amreli", "અમરેલી", "Babra", "બાબરા", "Babra", "બાબરા", "365421"),
            SeedLoc("Amreli", "અમરેલી", "Savarkundla", "સાવરકુંડલા", "Savarkundla", "સાવરકુંડલા", "364515"),
            SeedLoc("Amreli", "અમરેલી", "Rajula", "રાજુલા", "Rajula", "રાજુલા", "365560"),
            SeedLoc("Amreli", "અમરેલી", "Dhari", "ધારી", "Dhari", "ધારી", "365640"),

            SeedLoc("Anand", "આણંદ", "Anand", "આણંદ", "Karamsad", "કરમસદ", "388325"),
            SeedLoc("Anand", "આણંદ", "Anand", "આણંદ", "Vasad", "વાસદ", "388306"),
            SeedLoc("Anand", "આણંદ", "Anand", "આણંદ", "Boriavi", "બોરિયાવી", "388310"),
            SeedLoc("Anand", "આણંદ", "Borsad", "બોરસદ", "Borsad", "બોરસદ", "388540"),
            SeedLoc("Anand", "આણંદ", "Petlad", "પેટલાદ", "Petlad", "પેટલાદ", "388450"),
            SeedLoc("Anand", "આણંદ", "Umreth", "ઉમરેઠ", "Umreth", "ઉમરેઠ", "388220"),
            SeedLoc("Anand", "આણંદ", "Khambhat", "ખંભાત", "Khambhat", "ખંભાત", "388620"),

            SeedLoc("Aravalli", "અરવલ્લી", "Modasa", "મોડાસા", "Modasa", "મોડાસા", "383315"),
            SeedLoc("Aravalli", "અરવલ્લી", "Bayad", "બાયડ", "Bayad", "બાયડ", "383325"),
            SeedLoc("Aravalli", "અરવલ્લી", "Bhiloda", "ભિલોડા", "Bhiloda", "ભિલોડા", "383245"),

            SeedLoc("Banaskantha", "બનાસકાંઠા", "Palanpur", "પાલનપુર", "Palanpur", "પાલનપુર", "385001"),
            SeedLoc("Banaskantha", "બનાસકાંઠા", "Deesa", "ડીસા", "Deesa", "ડીસા", "385535"),
            SeedLoc("Banaskantha", "બનાસકાંઠા", "Tharad", "થરાદ", "Tharad", "થરાદ", "385565"),
            SeedLoc("Banaskantha", "બનાસકાંઠા", "Dhanera", "ધાનેરા", "Dhanera", "ધાનેરા", "385310"),
            SeedLoc("Banaskantha", "બનાસકાંઠા", "Vadgam", "વડગામ", "Vadgam", "વડગામ", "385410"),

            SeedLoc("Bharuch", "ભરૂચ", "Bharuch", "ભરૂચ", "Bharuch", "ભરૂચ", "392001"),
            SeedLoc("Bharuch", "ભરૂચ", "Ankleshwar", "અંકલેશ્વર", "Ankleshwar", "અંકલેશ્વર", "393001"),
            SeedLoc("Bharuch", "ભરૂચ", "Jambusar", "જંબુસર", "Jambusar", "જંબુસર", "392150"),
            SeedLoc("Bharuch", "ભરૂચ", "Jhagadia", "ઝઘડિયા", "Jhagadia", "ઝઘડિયા", "393110"),

            SeedLoc("Bhavnagar", "ભાવનગર", "Bhavnagar", "ભાવનગર", "Bhavnagar", "ભાવનગર", "364001"),
            SeedLoc("Bhavnagar", "ભાવનગર", "Mahuva", "મહુવા", "Mahuva", "મહુવા", "364290"),
            SeedLoc("Bhavnagar", "ભાવનગર", "Palitana", "પાલિતાણા", "Palitana", "પાલિતાણા", "364270"),
            SeedLoc("Bhavnagar", "ભાવનગર", "Talaja", "તળાજા", "Talaja", "તળાજા", "364140"),

            SeedLoc("Botad", "બોટાદ", "Botad", "બોટાદ", "Botad", "બોટાદ", "364710"),
            SeedLoc("Botad", "બોટાદ", "Gadhada", "ગઢડા", "Gadhada", "ગઢડા", "364750"),

            SeedLoc("Chhota Udaipur", "છોટા ઉદેપુર", "Chhota Udaipur", "છોટા ઉદેપુર", "Chhota Udaipur", "છોટા ઉદેપુર", "391165"),
            SeedLoc("Chhota Udaipur", "છોટા ઉદેપુર", "Bodeli", "બોડેલી", "Bodeli", "બોડેલી", "391135"),
            SeedLoc("Chhota Udaipur", "છોટા ઉદેપુર", "Sankheda", "સંખેડા", "Sankheda", "સંખેડા", "391145"),

            SeedLoc("Dahod", "દાહોદ", "Dahod", "દાહોદ", "Dahod", "દાહોદ", "389151"),
            SeedLoc("Dahod", "દાહોદ", "Limkheda", "લીમખેડા", "Limkheda", "લીમખેડા", "389140"),
            SeedLoc("Dahod", "દાહોદ", "Jhalod", "ઝાલોદ", "Jhalod", "ઝાલોદ", "389170"),

            SeedLoc("Devbhumi Dwarka", "દેવભૂમિ દ્વારકા", "Khambhalia", "ખંભાળિયા", "Khambhalia", "ખંભાળિયા", "361305"),
            SeedLoc("Devbhumi Dwarka", "દેવભૂમિ દ્વારકા", "Dwarka", "દ્વારકા", "Dwarka", "દ્વારકા", "361335"),

            SeedLoc("Gandhinagar", "ગાંધીનગર", "Gandhinagar", "ગાંધીનગર", "Adalaj", "અડાલજ", "382421"),
            SeedLoc("Gandhinagar", "ગાંધીનગર", "Kalol", "કલોલ", "Kalol", "કલોલ", "382721"),
            SeedLoc("Gandhinagar", "ગાંધીનગર", "Mansa", "માણસા", "Mansa", "માણસા", "382845"),
            SeedLoc("Gandhinagar", "ગાંધીનગર", "Dehgam", "દહેગામ", "Dehgam", "દહેગામ", "382305"),

            SeedLoc("Gir Somnath", "ગીર સોમનાથ", "Veraval", "વેરાવળ", "Veraval", "વેરાવળ", "362265"),
            SeedLoc("Gir Somnath", "ગીર સોમનાથ", "Una", "ઉના", "Una", "ઉના", "362560"),
            SeedLoc("Gir Somnath", "ગીર સોમનાથ", "Kodinar", "કોડીનાર", "Kodinar", "કોડીનાર", "362720"),

            SeedLoc("Jamnagar", "જામનગર", "Jamnagar", "જામનગર", "Jamnagar", "જામનગર", "361001"),
            SeedLoc("Jamnagar", "જામનગર", "Kalavad", "કાલાવડ", "Kalavad", "કાલાવડ", "361160"),
            SeedLoc("Jamnagar", "જામનગર", "Dhrol", "ધ્રોલ", "Dhrol", "ધ્રોલ", "361210"),

            SeedLoc("Junagadh", "જુનાગઢ", "Junagadh", "જુનાગઢ", "Junagadh", "જુનાગઢ", "362001"),
            SeedLoc("Junagadh", "જુનાગઢ", "Keshod", "કેશોદ", "Keshod", "કેશોદ", "362220"),
            SeedLoc("Junagadh", "જુનાગઢ", "Mangrol", "માંગરોળ", "Mangrol", "માંગરોળ", "362225"),
            SeedLoc("Junagadh", "જુનાગઢ", "Visavadar", "વિસાવદર", "Visavadar", "વિસાવદર", "362130"),

            SeedLoc("Kheda", "ખેડા", "Nadiad", "નડિયાદ", "Nadiad", "નડિયાદ", "387001"),
            SeedLoc("Kheda", "ખેડા", "Kapadvanj", "કપડવંજ", "Kapadvanj", "કપડવંજ", "387620"),
            SeedLoc("Kheda", "ખેડા", "Kheda", "ખેડા", "Kheda", "ખેડા", "387411"),
            SeedLoc("Kheda", "ખેડા", "Mehmedabad", "મહેમદાવાદ", "Mehmedabad", "મહેમદાવાદ", "387130"),

            SeedLoc("Kutch", "કચ્છ", "Bhuj", "ભુજ", "Bhuj", "ભુજ", "370001"),
            SeedLoc("Kutch", "કચ્છ", "Anjar", "અંજાર", "Anjar", "અંજાર", "370110"),
            SeedLoc("Kutch", "કચ્છ", "Mandvi", "માંડવી", "Mandvi", "માંડવી", "370465"),
            SeedLoc("Kutch", "કચ્છ", "Nakhatrana", "નખત્રાણા", "Nakhatrana", "નખત્રાણા", "370615"),

            SeedLoc("Mahisagar", "મહીસાગર", "Lunawada", "લુણાવાડા", "Lunawada", "લુણાવાડા", "389230"),
            SeedLoc("Mahisagar", "મહીસાગર", "Balasinor", "બાલાસિનોર", "Balasinor", "બાલાસિનોર", "388255"),

            SeedLoc("Mehsana", "મહેસાણા", "Mehsana", "મહેસાણા", "Mehsana", "મહેસાણા", "384001"),
            SeedLoc("Mehsana", "મહેસાણા", "Unjha", "ઉંઝા", "Unjha", "ઉંઝા", "384170"),
            SeedLoc("Mehsana", "મહેસાણા", "Visnagar", "વિસનગર", "Visnagar", "વિસનગર", "384315"),
            SeedLoc("Mehsana", "મહેસાણા", "Vijapur", "વિજાપુર", "Vijapur", "વિજાપુર", "382870"),
            SeedLoc("Mehsana", "મહેસાણા", "Kadi", "કડી", "Kadi", "કડી", "382715"),

            SeedLoc("Morbi", "મોરબી", "Morbi", "મોરબી", "Morbi", "મોરબી", "363641"),
            SeedLoc("Morbi", "મોરબી", "Wankaner", "વાંકાનેર", "Wankaner", "વાંકાનેર", "363621"),
            SeedLoc("Morbi", "મોરબી", "Halvad", "હળવદ", "Halvad", "હળવદ", "363330"),

            SeedLoc("Narmada", "નર્મદા", "Rajpipla", "રાજપીપળા", "Rajpipla", "રાજપીપળા", "393145"),
            SeedLoc("Narmada", "નર્મદા", "Dediapada", "દેડિયાપાડા", "Dediapada", "દેડિયાપાડા", "393040"),

            SeedLoc("Navsari", "નવસારી", "Navsari", "નવસારી", "Navsari", "નવસારી", "396445"),
            SeedLoc("Navsari", "નવસારી", "Chikhli", "ચીખલી", "Chikhli", "ચીખલી", "396521"),
            SeedLoc("Navsari", "નવસારી", "Gandevi", "ગણદેવી", "Gandevi", "ગણદેવી", "396360"),

            SeedLoc("Panchmahal", "પંચમહાલ", "Godhra", "ગોધરા", "Godhra", "ગોધરા", "389001"),
            SeedLoc("Panchmahal", "પંચમહાલ", "Halol", "હાલોલ", "Halol", "હાલોલ", "389350"),
            SeedLoc("Panchmahal", "પંચમહાલ", "Kalol", "કાલોલ", "Kalol", "કાલોલ", "389330"),

            SeedLoc("Patan", "પાટણ", "Patan", "પાટણ", "Patan", "પાટણ", "384265"),
            SeedLoc("Patan", "પાટણ", "Sidhpur", "સિદ્ધપુર", "Sidhpur", "સિદ્ધપુર", "384151"),
            SeedLoc("Patan", "પાટણ", "Radhanpur", "રાધનપુર", "Radhanpur", "રાધનપુર", "385340"),

            SeedLoc("Porbandar", "પોરબંદર", "Porbandar", "પોરબંદર", "Porbandar", "પોરબંદર", "360575"),
            SeedLoc("Porbandar", "પોરબંદર", "Ranavav", "રાણાવાવ", "Ranavav", "રાણાવાવ", "360550"),

            SeedLoc("Rajkot", "રાજકોટ", "Rajkot", "રાજકોટ", "Rajkot", "રાજકોટ", "360001"),
            SeedLoc("Rajkot", "રાજકોટ", "Gondal", "ગોંડલ", "Gondal", "ગોંડલ", "360311"),
            SeedLoc("Rajkot", "રાજકોટ", "Jetpur", "જેતપુર", "Jetpur", "જેતપુર", "360370"),
            SeedLoc("Rajkot", "રાજકોટ", "Jasdan", "જસદણ", "Jasdan", "જસદણ", "360050"),
            SeedLoc("Rajkot", "રાજકોટ", "Dhoraji", "ધોરાજી", "Dhoraji", "ધોરાજી", "360410"),

            SeedLoc("Sabarkantha", "સાબરકાંઠા", "Himatnagar", "હિંમતનગર", "Himatnagar", "હિંમતનગર", "383001"),
            SeedLoc("Sabarkantha", "સાબરકાંઠા", "Idar", "ઈડર", "Idar", "ઈડર", "383430"),
            SeedLoc("Sabarkantha", "સાબરકાંઠા", "Prantij", "પ્રાંતિજ", "Prantij", "પ્રાંતિજ", "383205"),

            SeedLoc("Surat", "સુરત", "Bardoli", "બારડોલી", "Bardoli", "બારડોલી", "394601"),
            SeedLoc("Surat", "સુરત", "Kamrej", "કામરેજ", "Kamrej", "કામરેજ", "394185"),
            SeedLoc("Surat", "સુરત", "Mahuva", "મહુવા", "Mahuva", "મહુવા", "394250"),
            SeedLoc("Surat", "સુરત", "Olpad", "ઓલપાડ", "Olpad", "ઓલપાડ", "394540"),
            SeedLoc("Surat", "સુરત", "Mandvi", "માંડવી", "Mandvi", "માંડવી", "394160"),

            SeedLoc("Surendranagar", "સુરેન્દ્રનગર", "Wadhwan", "વઢવાણ", "Surendranagar", "સુરેન્દ્રનગર", "363001"),
            SeedLoc("Surendranagar", "સુરેન્દ્રનગર", "Dhrangadhra", "ધ્રાંગધ્રા", "Dhrangadhra", "ધ્રાંગધ્રા", "363310"),
            SeedLoc("Surendranagar", "સુરેન્દ્રનગર", "Limbdi", "લીંબડી", "Limbdi", "લીંબડી", "363421"),

            SeedLoc("Tapi", "તાપી", "Vyara", "વ્યારા", "Vyara", "વ્યારા", "394650"),
            SeedLoc("Tapi", "તાપી", "Songadh", "સોનગઢ", "Songadh", "સોનગઢ", "394670"),

            SeedLoc("Dang", "ડાંગ", "Ahwa", "આહવા", "Ahwa", "આહવા", "394710"),
            SeedLoc("Dang", "ડાંગ", "Waghai", "વઘઈ", "Waghai", "વઘઈ", "394730"),

            SeedLoc("Vadodara", "વડોદરા", "Vadodara", "વડોદરા", "Vadodara", "વડોદરા", "390001"),
            SeedLoc("Vadodara", "વડોદરા", "Padra", "પાદરા", "Padra", "પાદરા", "391440"),
            SeedLoc("Vadodara", "વડોદરા", "Karjan", "કરજણ", "Karjan", "કરજણ", "391240"),
            SeedLoc("Vadodara", "વડોદરા", "Dabhoi", "ડભોઈ", "Dabhoi", "ડભોઈ", "391110"),
            SeedLoc("Vadodara", "વડોદરા", "Savli", "સાવલી", "Savli", "સાવલી", "391770"),

            SeedLoc("Valsad", "વલસાડ", "Valsad", "વલસાડ", "Valsad", "વલસાડ", "396001"),
            SeedLoc("Valsad", "વલસાડ", "Vapi", "વાપી", "Vapi", "વાપી", "396191"),
            SeedLoc("Valsad", "વલસાડ", "Dharampur", "ધરમપુર", "Dharampur", "ધરમપુર", "396050")
        )
        rows.map { r ->
            val cleanId = "${r.district}_${r.taluka}_${r.village}"
                .lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            LocationEntity(
                id = "loc_$cleanId",
                district = r.district,
                taluka = r.taluka,
                village = r.village,
                pinCode = r.pin,
                districtGu = r.districtGu,
                talukaGu = r.talukaGu,
                villageGu = r.villageGu
            )
        }
    }

    /**
     * Verified official Gujarat Bank IFSC branch entries.
     * Users can also look up any live RBI IFSC via official lookup or import full RBI CSV/JSON datasets.
     */
    val initialBanks: List<BankBranchEntity> by lazy {
        listOf(
            BankBranchEntity("SBIN0000315", "State Bank of India", "Anand Main", "Station Road, Anand", "Anand", "Anand", "Gujarat", true),
            BankBranchEntity("BARB0ANANDX", "Bank of Baroda", "Anand Main", "Station Road, Anand", "Anand", "Anand", "Gujarat", true),
            BankBranchEntity("BARB0KARAMS", "Bank of Baroda", "Karamsad", "Sardar Patel Road, Karamsad", "Karamsad", "Anand", "Gujarat", true),
            BankBranchEntity("HDFC0000183", "HDFC Bank", "Anand", "Amul Dairy Road, Anand", "Anand", "Anand", "Gujarat", true),
            BankBranchEntity("ICIC0000085", "ICICI Bank", "Anand", "Vidyanagar Road, Anand", "Anand", "Anand", "Gujarat", true),
            BankBranchEntity("SBIN0000462", "State Bank of India", "Rajkot Main", "Jawahar Road, Rajkot", "Rajkot", "Rajkot", "Gujarat", true),
            BankBranchEntity("BARB0RAJKOT", "Bank of Baroda", "Rajkot Main", "Dhebar Road, Rajkot", "Rajkot", "Rajkot", "Gujarat", true),
            BankBranchEntity("SBIN0000488", "State Bank of India", "Surat Main", "Chowk Bazaar, Surat", "Surat", "Surat", "Gujarat", true),
            BankBranchEntity("BARB0BARDOL", "Bank of Baroda", "Bardoli", "Station Road, Bardoli", "Bardoli", "Surat", "Gujarat", true),
            BankBranchEntity("SBIN0000419", "State Bank of India", "Mehsana Main", "Station Road, Mehsana", "Mehsana", "Mehsana", "Gujarat", true),
            BankBranchEntity("BARB0MEHSAN", "Bank of Baroda", "Mehsana", "Rajmahel Road, Mehsana", "Mehsana", "Mehsana", "Gujarat", true),
            BankBranchEntity("SBIN0000443", "State Bank of India", "Palanpur", "Station Road, Palanpur", "Palanpur", "Banaskantha", "Gujarat", true),
            BankBranchEntity("BARB0PALANP", "Bank of Baroda", "Palanpur", "Guru Nanak Chowk, Palanpur", "Palanpur", "Banaskantha", "Gujarat", true),
            BankBranchEntity("SBIN0000334", "State Bank of India", "Bhavnagar Main", "Diwanpara Road, Bhavnagar", "Bhavnagar", "Bhavnagar", "Gujarat", true),
            BankBranchEntity("SBIN0000302", "State Bank of India", "Ahmedabad Main", "Bhadra, Lal Darwaja, Ahmedabad", "Ahmedabad", "Ahmedabad", "Gujarat", true),
            BankBranchEntity("BARB0VADODA", "Bank of Baroda", "Mandvi Vadodara", "Mandvi, Vadodara", "Vadodara", "Vadodara", "Gujarat", true),
            BankBranchEntity("UTIB0000003", "Axis Bank", "Ahmedabad Main", "C.G. Road, Navrangpura, Ahmedabad", "Ahmedabad", "Ahmedabad", "Gujarat", true),
            BankBranchEntity("PUNB0004300", "Punjab National Bank", "Anand", "Station Road, Anand", "Anand", "Anand", "Gujarat", true),
            BankBranchEntity("UBIN0530921", "Union Bank of India", "Nadiad", "Santram Road, Nadiad", "Nadiad", "Kheda", "Gujarat", true),
            BankBranchEntity("CNRB0000178", "Canara Bank", "Junagadh", "MG Road, Junagadh", "Junagadh", "Junagadh", "Gujarat", true),
            BankBranchEntity("GSCB0000001", "The Gujarat State Co-operative Bank Ltd", "Head Office Ahmedabad", "Sahakar Bhavan, Relief Road, Ahmedabad", "Ahmedabad", "Ahmedabad", "Gujarat", true),
            BankBranchEntity("BARB0BGGBXX", "Baroda Gujarat Gramin Bank", "Bharuch Head Office", "Skyline Building, Bharuch", "Bharuch", "Bharuch", "Gujarat", true),
            BankBranchEntity("SBIN0RRUTGB", "Saurashtra Gramin Bank", "Rajkot Head Office", "LIC Building, Tagore Road, Rajkot", "Rajkot", "Rajkot", "Gujarat", true)
        )
    }

    val defaultStaff: List<StaffEntity> by lazy {
        listOf(
            StaffEntity(
                id = "staff_super_admin",
                staffName = "Super Admin (Director)",
                role = "SUPER_ADMIN",
                phone = "",
                email = "",
                active = true
            ),
            StaffEntity(
                id = "staff_field_manager",
                staffName = "Field Manager",
                role = "MANAGER",
                phone = "",
                email = "",
                active = true
            ),
            StaffEntity(
                id = "staff_data_operator",
                staffName = "Data Entry Operator",
                role = "DATA_ENTRY",
                phone = "",
                email = "",
                active = true
            )
        )
    }

    private data class SeedLoc(
        val district: String,
        val districtGu: String,
        val taluka: String,
        val talukaGu: String,
        val village: String,
        val villageGu: String,
        val pin: String
    )
}
