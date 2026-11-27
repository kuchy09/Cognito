package com.example.data.curriculum

object CurriculumRepository {
    val textbooks: List<Textbook> = listOf(
        Textbook(
            id = "chem-acids-bases",
            subject = "Chemistry",
            title = "Foundations of Acids, Bases & Stoichiometry",
            gradeLevel = "Secondary Form 3–4",
            summary = "Complete curriculum text covering Bronsted-Lowry proton transfer, logarithmic pH scales, and quantitative titration.",
            isGirlsStemSpotlight = true,
            chapters = listOf(
                TextbookChapter(
                    id = "chem-ch1",
                    number = 1,
                    title = "Logarithmic pH Scale & Neutralization",
                    readingMinutes = 8,
                    textbookProse = "An Arrhenius acid increases the concentration of hydronium ions H3O+ in aqueous solution, whereas a Bronsted-Lowry acid is a proton (H+) donor and a base is a proton acceptor. Pure water undergoes auto-ionization at 25°C such that Kw = [H3O+][OH-] = 1.0 × 10^-14 mol^2/L^2. Because hydronium concentrations span fourteen orders of magnitude, chemists define pH = -log10([H3O+]). A neutral solution at 25°C has [H3O+] = 1.0 × 10^-7 M, giving pH = 7.0. Each decrease of 1.0 pH unit represents a tenfold increase in hydronium ion concentration. During neutralization of a strong monoprotic acid such as HCl with a strong base such as NaOH, H3O+ reacts with OH- to form 2 H2O, and at the equivalence point moles of acid equal moles of base (Ma * Va = Mb * Vb).",
                    warmNarration = "Welcome back! Imagine you're holding two clear beakers—one filled with tangy lemon juice and the other with pure water. At the molecular level, what separates them is a tiny subatomic traveler: a proton, written as H+. An acid is simply a generous proton donor, while a base is a ready proton acceptor. Even in completely pure water at 25 degrees Celsius, a few water molecules trade protons with each other! That creates an exact balance where the ion product Kw equals 1.0 times 10 to the minus 14. Now, writing 0.0000001 moles per liter gets tiring fast, right? That is why scientists invented the pH scale: pH equals negative log base 10 of the hydronium concentration. Because it is logarithmic, moving from pH 6 down to pH 5 does not mean just a little more acid—it means ten times more H3O+ ions! And when you carefully drip NaOH base into HCl acid during a titration, every OH- pairs up with an H3O+ to form water until their moles match identically: Ma times Va equals Mb times Vb.",
                    complexConceptTitle = "Logarithmic pH & Equivalence Point Inflection",
                    visualizationPrompt = "Clean scientific diagram showing the 0–14 pH logarithmic scale with tenfold [H3O+] concentration jumps and an S-shaped titration curve peaking sharply at pH 7.0 equivalence point.",
                    diagramType = "acid_base_scale",
                    keyEquation = "pH = -log₁₀[H₃O⁺]   |   MₐVₐ = M_bV_b",
                    keyLabels = listOf("0–2 Strong Acid", "10× per pH step", "pH 7 Equivalence", "12–14 Strong Base")
                ),
                TextbookChapter(
                    id = "chem-ch2",
                    number = 2,
                    title = "Atomic Orbitals & Electron Shells",
                    readingMinutes = 7,
                    textbookProse = "In the quantum mechanical model of the atom, electrons occupy quantized energy shells (n = 1, 2, 3...) and subshells (s, p, d, f) rather than classical planetary tracks. The Pauli Exclusion Principle states that no two electrons in an atom may share the same four quantum numbers, limiting each orbital to at most two electrons with opposite spins. Valence electrons in the outermost shell govern chemical bonding: atoms tend toward full octets either by transferring electrons (ionic bonding) or sharing electron pairs (covalent bonding).",
                    warmNarration = "Let's zoom all the way inside an atom together. Instead of planets orbiting on flat metal rings, electrons live in probability clouds called orbitals, arranged in energy shells n equals 1, 2, and 3. Think of it like seats in an auditorium—the Pauli Exclusion Principle guarantees that each specific orbital seat holds at most two electrons, and they must have opposite spins. The electrons sitting in the very outer row, called valence electrons, are the social connectors of chemistry: they decide whether atoms transfer electrons to form ionic salts or share pairs in covalent molecules.",
                    complexConceptTitle = "Quantized Electron Shells & Valence Octet",
                    visualizationPrompt = "Cross-sectional Bohr-quantum atomic orbital diagram showing K (n=1, 2e-), L (n=2, 8e-), and M (n=3) shells with paired opposite-spin electrons around a dense proton-neutron nucleus.",
                    diagramType = "atom_orbit",
                    keyEquation = "Max electrons per shell = 2n²",
                    keyLabels = listOf("Nucleus (p⁺, n⁰)", "n=1 (2 e⁻)", "n=2 (8 e⁻)", "Valence Shell")
                )
            )
        ),
        Textbook(
            id = "phys-optics-circuits",
            subject = "Physics",
            title = "Optics, Wave Refraction & Direct Current Circuits",
            gradeLevel = "Secondary Form 3–4",
            summary = "Zero-loss reference on Snell's Law, chromatic prism dispersion, Ohm's Law, and electromagnetic induction.",
            chapters = listOf(
                TextbookChapter(
                    id = "phys-ch1",
                    number = 1,
                    title = "Snell's Law & Chromatic Dispersion in Prisms",
                    readingMinutes = 8,
                    textbookProse = "When a light wave crosses an interface between two transparent media of refractive indices n1 and n2, its frequency f remains invariant while its phase speed v = c / n and wavelength lambda = v / f change. Snell's Law relates the angle of incidence theta1 and angle of refraction theta2—both measured from the surface normal—by n1 * sin(theta1) = n2 * sin(theta2). Because glass exhibits normal dispersion, shorter-wavelength violet light (~400 nm) experiences a slightly higher refractive index than longer-wavelength red light (~700 nm), causing white light to fan out into a continuous visible spectrum.",
                    warmNarration = "Picture a beam of white sunlight striking a triangular glass prism. As the wave steps from fast air into denser glass, one crucial property never changes: its frequency f stays locked. However, its speed slows down to c divided by n, which bends its path toward the perpendicular normal line according to Snell's Law: n1 times sine of theta1 equals n2 times sine of theta2. Here is the beautiful twist: glass slows down short violet waves around 400 nanometers slightly more than long red waves around 700 nanometers. That tiny difference in refractive index fans a single white beam into every color of the rainbow!",
                    complexConceptTitle = "Snell's Law & Wavelength-Dependent Dispersion",
                    visualizationPrompt = "Crisp physics diagram of white light entering a triangular glass prism, showing the perpendicular surface normal, incident angle θ1, refracted angle θ2, and separation of red (700 nm) to violet (400 nm) beams.",
                    diagramType = "prism_refraction",
                    keyEquation = "n₁ sin(θ₁) = n₂ sin(θ₂)   |   v = c / n",
                    keyLabels = listOf("Surface Normal", "Incident θ₁", "Glass Index n₂", "400nm–700nm Spectrum")
                ),
                TextbookChapter(
                    id = "phys-ch2",
                    number = 2,
                    title = "Ohm's Law, Power Dissipation & Magnetic Coils",
                    readingMinutes = 9,
                    textbookProse = "In an ohmic conductor at constant temperature, electric current I (measured in amperes, C/s) is directly proportional to potential difference V (volts) and inversely proportional to resistance R (ohms): V = I * R. Electrical power dissipated as thermal energy or work is P = V * I = I^2 * R. When current flows through a helical solenoid of N turns and length L, it generates an axial magnetic field B = mu0 * (N / L) * I, demonstrating the direct link between electricity and magnetism.",
                    warmNarration = "Think of voltage V as the electrical push driving charges around a closed loop, and resistance R as the narrow corridor that opposes their flow. Ohm's Law captures that balance cleanly: V equals I times R. Double the voltage and you double the current; double the resistance and current drops in half. Every second those charges push through a resistor, they transfer energy at a rate P equals V times I. And when we wrap that wire into a tight coil of N turns, the moving current creates a concentrated magnetic field right down the center of the coil: B equals mu-nought times N over L times I!",
                    complexConceptTitle = "Ohm's Law & Solenoid Magnetic Flux",
                    visualizationPrompt = "Schematic physics illustration linking a battery-resistor circuit (V = I·R) to a copper solenoid coil surrounded by symmetric axial magnetic field loops.",
                    diagramType = "circuit_ohms",
                    keyEquation = "V = I · R   |   P = V · I   |   B = μ₀(N/L)I",
                    keyLabels = listOf("EMF Voltage (V)", "Current Flow (I)", "Load Resistance (R)", "Axial B-Field")
                )
            )
        ),
        Textbook(
            id = "bio-cellular-energy",
            subject = "Biology",
            title = "Cellular Bioenergetics & Photosynthesis",
            gradeLevel = "Secondary Form 2–4",
            summary = "Detailed study of ATP synthesis, glycolysis, mitochondrial respiration, and chloroplast light reactions.",
            isGirlsStemSpotlight = true,
            chapters = listOf(
                TextbookChapter(
                    id = "bio-ch1",
                    number = 1,
                    title = "Aerobic Respiration & ATP Yield",
                    readingMinutes = 7,
                    textbookProse = "Aerobic cellular respiration oxidizes glucose (C6H12O6) in the presence of oxygen (6 O2) to produce 6 CO2, 6 H2O, and approximately 30 to 32 molecules of adenosine triphosphate (ATP). Stage 1, glycolysis in the cytosol, splits 6-carbon glucose into two 3-carbon pyruvate molecules with a net gain of 2 ATP and 2 NADH. Stages 2 and 3—the citric acid cycle in the mitochondrial matrix and oxidative phosphorylation across the inner cristae membrane—use a proton gradient and ATP synthase to generate the vast majority of cellular ATP.",
                    warmNarration = "Every heartbeat and every thought you have right now runs on a single rechargeable molecular battery called ATP. How does a cell charge those batteries from food? It runs a three-act relay! First, in the watery cytosol outside the mitochondria, glycolysis breaks a six-carbon glucose molecule in half into two three-carbon pyruvates, netting 2 ATP right away. Next, inside the mitochondrion's inner folds—the cristae—the citric acid cycle strips high-energy electrons onto NADH carriers, which power a proton pump and the spinning molecular turbine called ATP synthase to yield 30 to 32 total ATP per glucose!",
                    complexConceptTitle = "Mitochondrial Proton Gradient & ATP Synthase",
                    visualizationPrompt = "Cross-section diagram of a mitochondrion showing cytosolic glycolysis (2 ATP), inner matrix Krebs cycle, and H+ proton gradient driving ATP synthase across cristae.",
                    diagramType = "cell_energy",
                    keyEquation = "C₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + ~32 ATP",
                    keyLabels = listOf("Cytosol: Glycolysis", "2 Pyruvate", "Cristae H⁺ Gradient", "~32 ATP Yield")
                )
            )
        ),
        Textbook(
            id = "math-quadratics",
            subject = "Mathematics",
            title = "Quadratic Functions, Discriminants & Modeling",
            gradeLevel = "Secondary Form 3–4",
            summary = "Algebraic and geometric mastery of parabolas, vertex form, and the quadratic formula.",
            chapters = listOf(
                TextbookChapter(
                    id = "math-ch1",
                    number = 1,
                    title = "The Discriminant & Parabolic Roots",
                    readingMinutes = 6,
                    textbookProse = "Any quadratic equation ax^2 + bx + c = 0 (with a != 0) has solutions given by x = (-b ± sqrt(b^2 - 4ac)) / (2a). The expression Delta = b^2 - 4ac is called the discriminant. When Delta > 0, the parabola y = ax^2 + bx + c crosses the x-axis at two distinct real roots. When Delta = 0, its vertex x_v = -b / (2a) touches the x-axis at one repeated root. When Delta < 0, there are no real x-intercepts and the solutions are complex conjugates.",
                    warmNarration = "Imagine throwing a ball upward—its height over time traces a smooth U-shaped curve called a parabola. When we ask where that curve crosses the ground (y equals zero), the quadratic formula gives us an exact compass: x equals negative b plus or minus the square root of b squared minus 4ac, all divided by 2a. Look closely inside that square root—b squared minus 4ac is the discriminant Delta. If Delta is positive, the curve slices the axis twice; if Delta equals zero, the turning vertex just kisses the axis once; and if Delta is negative, the parabola hovers completely above or below the axis!",
                    complexConceptTitle = "Discriminant Δ = b² - 4ac & Vertex Symmetry",
                    visualizationPrompt = "Coordinate plane graphing three parabolas showing Δ > 0 (two x-intercepts), Δ = 0 (tangent vertex at -b/2a), and Δ < 0 (no real intercepts).",
                    diagramType = "quadratic_curve",
                    keyEquation = "x = (-b ± √(b² - 4ac)) / 2a   |   Δ = b² - 4ac",
                    keyLabels = listOf("Axis x = -b/2a", "Δ > 0: 2 Roots", "Δ = 0: 1 Root", "Δ < 0: 0 Real Roots")
                )
            )
        )
    )

    val quizzes: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q-chem-1",
            subject = "Chemistry",
            topic = "pH Scale",
            prompt = "A solution's pH drops from pH 6.0 to pH 4.0. How does its hydronium ion concentration [H3O+] change?",
            options = listOf(
                "Increases by a factor of 2",
                "Increases by a factor of 20",
                "Increases by a factor of 100",
                "Decreases by a factor of 100"
            ),
            correctIndex = 2,
            explanation = "Because pH = -log10([H3O+]), each 1-unit decrease multiplies [H3O+] by 10. A 2-unit drop (6 to 4) increases [H3O+] by 10² = 100 times."
        ),
        QuizQuestion(
            id = "q-chem-2",
            subject = "Chemistry",
            topic = "Titration Stoichiometry",
            prompt = "How many mL of 0.10 M NaOH are needed to completely neutralize 25.0 mL of 0.20 M HCl?",
            options = listOf("12.5 mL", "25.0 mL", "50.0 mL", "75.0 mL"),
            correctIndex = 2,
            explanation = "Since HCl and NaOH react 1:1, Ma·Va = Mb·Vb → (0.20 M)(25.0 mL) = (0.10 M)(Vb) → Vb = 50.0 mL."
        ),
        QuizQuestion(
            id = "q-phys-1",
            subject = "Physics",
            topic = "Snell's Law & Dispersion",
            prompt = "When light travels from air (n = 1.00) into crown glass (n = 1.52), which quantity remains unchanged?",
            options = listOf("Wave speed v", "Wavelength λ", "Frequency f", "Direction of propagation"),
            correctIndex = 2,
            explanation = "Frequency f is fixed by the light source and stays constant across boundaries, while speed (v = c/n) and wavelength (λ = v/f) decrease in denser media."
        ),
        QuizQuestion(
            id = "q-phys-2",
            subject = "Physics",
            topic = "Ohm's Law",
            prompt = "A 12 V battery drives current through a 4.0 Ω resistor. What power is dissipated by the resistor?",
            options = listOf("3.0 W", "16 W", "36 W", "48 W"),
            correctIndex = 2,
            explanation = "First find current I = V/R = 12 V / 4.0 Ω = 3.0 A. Then power P = V·I = 12 V × 3.0 A = 36 W."
        ),
        QuizQuestion(
            id = "q-bio-1",
            subject = "Biology",
            topic = "Cellular Respiration",
            prompt = "Where does glycolysis take place, and what is its net ATP yield per glucose molecule?",
            options = listOf(
                "Mitochondrial matrix; 32 ATP",
                "Cytosol; 2 net ATP",
                "Chloroplast stroma; 6 ATP",
                "Inner mitochondrial cristae; 28 ATP"
            ),
            correctIndex = 1,
            explanation = "Glycolysis occurs in the cytosol without requiring oxygen, splitting glucose into two pyruvates for a net yield of 2 ATP and 2 NADH."
        ),
        QuizQuestion(
            id = "q-math-1",
            subject = "Mathematics",
            topic = "Quadratic Discriminant",
            prompt = "For 2x² - 4x + 2 = 0, what is the discriminant Δ = b² - 4ac and what does it indicate?",
            options = listOf(
                "Δ = 16; two distinct real roots",
                "Δ = 0; one repeated real root",
                "Δ = -16; no real roots",
                "Δ = 8; two irrational roots"
            ),
            correctIndex = 1,
            explanation = "Here a = 2, b = -4, c = 2. Δ = (-4)² - 4(2)(2) = 16 - 16 = 0, meaning the vertex touches the x-axis at exactly one repeated root (x = 1)."
        )
    )

    val studyCircles: List<StudyCircle> = listOf(
        StudyCircle(
            name = "Girls in STEM Circle",
            focus = "Peer mentorship, scholarship prep & secondary science confidence",
            memberCount = 142,
            mentorName = "Amina K.",
            isGirlsInStem = true
        ),
        StudyCircle(
            name = "Teacher Mentorship Hub",
            focus = "Pedagogy guides & large-class differentiation strategies",
            memberCount = 58,
            mentorName = "Mr. Ochieng"
        ),
        StudyCircle(
            name = "Offline Exam Prep",
            focus = "Shared EPUB summaries, lab takeaways & past-paper drills",
            memberCount = 215,
            mentorName = "Daniel M."
        )
    )
}
