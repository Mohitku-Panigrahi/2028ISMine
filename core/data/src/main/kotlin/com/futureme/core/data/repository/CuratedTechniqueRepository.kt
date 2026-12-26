package com.futureme.core.data.repository

import com.futureme.core.domain.TechniqueRepository
import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.BodyZone
import com.futureme.core.model.EvidenceReference
import com.futureme.core.model.EvidenceTier
import com.futureme.core.model.ExperienceLevel
import com.futureme.core.model.MeasurementType
import com.futureme.core.model.ProtocolExercise
import com.futureme.core.model.TechniqueCategory
import com.futureme.core.model.TechniqueItem
import com.futureme.core.model.TrainingProtocolSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first evidence-graded Technique Archive (Phase 10).
 * Every technique includes full paper metadata (title, authors, date, DOI/PMID, URL,
 * exact claim supported, and honest limitations). Never presents unverified trends as proof.
 */
@Singleton
class CuratedTechniqueRepository @Inject constructor() : TechniqueRepository {

    private val acsm2026 = EvidenceReference(
        paperTitle = "Resistance Training Prescription for Muscle Function, Hypertrophy, and Physical Performance in Healthy Adults: An Overview of Reviews",
        authors = "Currier BS et al.",
        publicationDate = "2026-04",
        doiOrPmid = "PMID: 41843416 / doi:10.1249/MSS.0000000000003897",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/41843416/",
        evidenceType = "Overview of 137 systematic reviews (>30,000 participants)",
        claimSupported = "Progressive resistance volume and consistency drive strength and hypertrophy; set structure itself rarely beats volume-matched traditional sets.",
        limitations = "Synthesizes healthy adult trials (>=18 yr); does not establish superiority of specialized set schemes over equal-volume traditional training."
    )

    private val acsm2009 = EvidenceReference(
        paperTitle = "Progression models in resistance training for healthy adults",
        authors = "American College of Sports Medicine",
        publicationDate = "2009-03",
        doiOrPmid = "PMID: 19204579 / doi:10.1249/MSS.0b013e3181915670",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/19204579/",
        evidenceType = "ACSM Position Stand",
        claimSupported = "Gradual overload (2–10% load or rep progression) and prioritizing multi-joint exercises support long-term strength adaptation.",
        limitations = "Largely based on quantifiable external load; supplement with 2026 ACSM overview for modern hypertrophy/volume synthesis."
    )

    private val who2020 = EvidenceReference(
        paperTitle = "World Health Organization 2020 guidelines on physical activity and sedentary behaviour",
        authors = "Bull FC et al.",
        publicationDate = "2020-12",
        doiOrPmid = "PMID: 33239350 / doi:10.1136/bjsports-2020-102955",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/33239350/",
        evidenceType = "WHO Global Public Health Guideline",
        claimSupported = "150–300 min/wk moderate aerobic activity plus >=2 days/wk major muscle strengthening improves health and functional fitness.",
        limitations = "Population minimum baseline; must be scaled down during illness or acute fatigue."
    )

    private val ladderCardozo2023 = EvidenceReference(
        paperTitle = "Pyramidal resistance training: A brief review of acute responses and long-term adaptations",
        authors = "Cardozo DC, Destro DS",
        publicationDate = "2023-07",
        doiOrPmid = "PMID: 37330772 / doi:10.1016/j.jbmt.2023.04.070",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/37330772/",
        evidenceType = "Brief Review (15 studies)",
        claimSupported = "Pyramidal/ascending-descending schemes match traditional straight-set strength and hypertrophy when volume is equated and offer training variety.",
        limitations = "Does NOT prove superiority over traditional sets; superiority claims remain speculative."
    )

    private val pyramidAngleri2017 = EvidenceReference(
        paperTitle = "Crescent pyramid and drop-set systems do not promote greater strength gains, muscle hypertrophy, and changes on muscle architecture compared with traditional resistance training",
        authors = "Angleri V, Ugrinowitsch C, Libardi CA",
        publicationDate = "2017-02",
        doiOrPmid = "PMID: 28130627 / doi:10.1007/s00421-016-3529-1",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/28130627/",
        evidenceType = "Randomized Controlled Trial (n=32, 12 weeks)",
        claimSupported = "When total training volume is equalized, crescent pyramid and drop sets yield similar strength and hypertrophy (+7.5% vs +7.6%) to straight sets.",
        limitations = "Tested trained young men on lower-body exercises; does not establish superiority."
    )

    private val supersetZhang2025 = EvidenceReference(
        paperTitle = "Superset Versus Traditional Resistance Training Prescriptions: A Systematic Review and Meta-analysis",
        authors = "Zhang X et al.",
        publicationDate = "2025-04",
        doiOrPmid = "PMID: 39903375 / doi:10.1007/s40279-025-02176-8",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/39903375/",
        evidenceType = "Systematic Review & Meta-analysis (19 studies, n=313)",
        claimSupported = "Agonist-antagonist supersets shorten session duration while maintaining comparable chronic strength and hypertrophy.",
        limitations = "Raises acute lactate and RPE (SMD=0.77); same-muscle supersets reduce total volume load (SMD=-1.08)."
    )

    private val dropSetHavers2026 = EvidenceReference(
        paperTitle = "Acute and Chronic Effects of Drop-Set Training: A Meta-Analysis and Systematic Review",
        authors = "Havers T et al.",
        publicationDate = "2026",
        doiOrPmid = "PMID: 41920484 / doi:10.1186/s40798-026-01012-1",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/41920484/",
        evidenceType = "Systematic Review & Meta-analysis (12 studies, n=274)",
        claimSupported = "Drop sets produce similar hypertrophy (SMD=0.04) and strength (SMD=-0.04) in ~1/2 to 1/3 the session time of traditional sets.",
        limitations = "Significantly higher acute RPE (SMD=1.62) and blood lactate (SMD=0.67); no superiority over volume-matched traditional sets."
    )

    private val circuitRamos2021 = EvidenceReference(
        paperTitle = "Effects of Resistance Circuit-Based Training on Body Composition, Strength and Cardiorespiratory Fitness: A Systematic Review and Meta-Analysis",
        authors = "Ramos-Campo DJ et al.",
        publicationDate = "2021-05",
        doiOrPmid = "PMID: 33924785 / doi:10.3390/biology10050377",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/33924785/",
        evidenceType = "Systematic Review & Meta-analysis (45 studies)",
        claimSupported = "Circuit training concurrently improves VO2max (+6.3%), lean mass (+1.9%), fat mass (-4.3%), and general strength.",
        limitations = "Short rest intervals limit maximal 1RM strength optimization compared to heavy straight-set training."
    )

    private val pushupKotarsky2018 = EvidenceReference(
        paperTitle = "Effect of Progressive Calisthenic Push-up Training on Muscle Strength and Thickness",
        authors = "Kotarsky CJ et al.",
        publicationDate = "2018-03",
        doiOrPmid = "PMID: 29466268 / doi:10.1519/JSC.0000000000002345",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/29466268/",
        evidenceType = "Randomized Trial (n=23, 4 weeks)",
        claimSupported = "Progressive leverage push-up variations improve pressing strength comparably to matched bench press training.",
        limitations = "Short 4-week duration; bodyweight push-ups eventually reach a loading ceiling unless leverage or external resistance increases."
    )

    private val squatTakai2013 = EvidenceReference(
        paperTitle = "Effects of body mass-based squat training in adolescent boys",
        authors = "Takai Y et al.",
        publicationDate = "2013-03",
        doiOrPmid = "PMID: 24149726",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/24149726/",
        evidenceType = "Controlled Intervention Trial (8 weeks)",
        claimSupported = "Regular bodyweight squat training improves knee-extensor thickness (+3.2%) and lower-body strength (+16.0%) in beginners.",
        limitations = "Conducted in adolescent boys; advanced lifters require unilateral progressions or external load for continued overload."
    )

    private val mobilityAlizadeh2023 = EvidenceReference(
        paperTitle = "Resistance Training Induces Improvements in Range of Motion: A Systematic Review and Meta-Analysis",
        authors = "Alizadeh S et al.",
        publicationDate = "2023-03",
        doiOrPmid = "PMID: 36622555 / doi:10.1007/s40279-022-01804-x",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/36622555/",
        evidenceType = "Systematic Review & Meta-analysis (55 studies)",
        claimSupported = "Externally loaded full-ROM resistance training improves joint ROM (ES=0.73) comparably to static stretching.",
        limitations = "Bodyweight-only movements alone produced smaller ROM changes than externally loaded full-ROM resistance."
    )

    private val stretchWarneke2025 = EvidenceReference(
        paperTitle = "Practical recommendations on stretching exercise: A Delphi consensus statement of international research experts",
        authors = "Warneke K et al.",
        publicationDate = "2025",
        doiOrPmid = "PMID: 40513717 / doi:10.1016/j.jshs.2025.101067",
        sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/40513717/",
        evidenceType = "International Expert Delphi Consensus (20 experts)",
        claimSupported = "Stretching effectively improves chronic ROM and serves as comfortable warm-up/movement practice.",
        limitations = "Consensus explicitly rejects claims that stretching prevents all injuries, fixes posture, builds muscle, or speeds acute recovery."
    )

    private val curatedItems: List<TechniqueItem> = listOf(
        TechniqueItem(
            id = "tech-ladder-squat-pushup",
            title = "Descending Squat + Ascending Push-Up Ladder (10 Rounds)",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.MODERATE_EVIDENCE,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            summary = "Round 1 starts with 10 squats + 1 push-up; each round shifts by 1 rep until Round 10 finishes at 1 squat + 10 push-ups (55 squats + 55 push-ups total).",
            expectedBenefit = "Time-efficient upper/lower alternating density that balances local fatigue and builds bodyweight muscular endurance.",
            safeInstructions = "Move with clean depth and rigid plank tension. Rest 30–60s between rounds or scale starting reps (e.g. 6 rounds) if form breaks.",
            suggestedFrequency = "2–3 sessions/week on non-consecutive days",
            limitations = "Not superior to traditional straight sets when total volume is matched (Angleri 2017; Cardozo 2023). Stop immediately if joint pain occurs.",
            citation = "${ladderCardozo2023.authors} (${ladderCardozo2023.publicationDate}); ${pyramidAngleri2017.authors} (2017)",
            publicationYear = 2023,
            defaultTargetQuantity = 110.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS,
            targetBodyZones = listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES, BodyZone.CHEST, BodyZone.TRICEPS, BodyZone.SHOULDERS),
            evidenceReferences = listOf(ladderCardozo2023, pyramidAngleri2017, acsm2026),
            protocolSpec = TrainingProtocolSpec(
                id = "proto-ladder-10",
                rounds = 10,
                isLadder = true,
                exercises = listOf(
                    ProtocolExercise("Squats", startReps = 10, endReps = 1),
                    ProtocolExercise("Push-ups", startReps = 1, endReps = 10)
                ),
                restSecondsBetweenRounds = 45,
                restGuidance = "Scale rest 30–90s based on breathing and form"
            )
        ),
        TechniqueItem(
            id = "tech-progressive-resistance",
            title = "Double-Progression Calisthenics & Resistance",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Increase reps smoothly within a target range (e.g., 8–12) before advancing leverage, tempo, or resistance.",
            expectedBenefit = "Most reliable long-term method for building muscular strength and hypertrophy across all experience levels.",
            safeInstructions = "Leave 1–3 reps in reserve on most sets; rest 90–120s between working sets.",
            suggestedFrequency = "2–4 non-consecutive days/week per zone",
            limitations = "Consistency and gradual volume progression drive outcomes rather than extreme single workouts (Currier 2026).",
            citation = acsm2026.paperTitle,
            publicationYear = 2026,
            defaultTargetQuantity = 1000.0,
            defaultDurationDays = 60L,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS,
            targetBodyZones = listOf(BodyZone.CHEST, BodyZone.UPPER_BACK, BodyZone.QUADRICEPS, BodyZone.GLUTES),
            evidenceReferences = listOf(acsm2026, acsm2009)
        ),
        TechniqueItem(
            id = "tech-pushup-leverage",
            title = "Progressive Leverage Push-Up Ladder",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Progress chest, triceps, and shoulder demand from wall/incline push-ups -> knee push-ups -> floor -> decline/weighted variations.",
            expectedBenefit = "Builds measurable upper-body pressing strength comparable to barbell pressing when effort is matched.",
            safeInstructions = "Keep elbows ~45 deg from torso and core braced; advance leverage only once 3x12 feels crisp.",
            suggestedFrequency = "2–3 sessions/week",
            limitations = "Standard floor push-ups hit a strength ceiling once >25 reps/set are easy unless leverage or load increases (Kotarsky 2018).",
            citation = "${pushupKotarsky2018.authors}, J Strength Cond Res",
            publicationYear = 2018,
            defaultTargetQuantity = 500.0,
            defaultDurationDays = 45L,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS,
            targetBodyZones = listOf(BodyZone.CHEST, BodyZone.TRICEPS, BodyZone.SHOULDERS, BodyZone.ABS),
            evidenceReferences = listOf(pushupKotarsky2018, acsm2026)
        ),
        TechniqueItem(
            id = "tech-squat-progression",
            title = "Lower-Body Squat & Split-Squat Progression",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Progress from assisted squats -> full bodyweight squats -> Bulgarian split squats or goblet squats.",
            expectedBenefit = "Strengthens quadriceps, glutes, hamstrings, and hip stability with minimal equipment.",
            safeInstructions = "Track knees smoothly in line with toes; use heel elevation or box target if ankle mobility limits depth.",
            suggestedFrequency = "2–3 sessions/week",
            limitations = "Bilateral bodyweight squats require unilateral or weighted progression for strength gains past beginner stage (Takai 2013).",
            citation = "${squatTakai2013.authors} (2013); ${acsm2026.authors} (2026)",
            publicationYear = 2013,
            defaultTargetQuantity = 600.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS,
            targetBodyZones = listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES, BodyZone.HAMSTRINGS, BodyZone.CALVES),
            evidenceReferences = listOf(squatTakai2013, acsm2026)
        ),
        TechniqueItem(
            id = "tech-pullup-progression",
            title = "Vertical & Horizontal Pull Progression (Rows -> Pull-ups)",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Build upper back, biceps, and grip strength using inverted rows, scapular pull-ups, slow negatives, and strict pull-ups.",
            expectedBenefit = "Balances pushing-heavy workouts and develops posterior shoulder, lat, and forearm capacity.",
            safeInstructions = "Initiate each rep by depressing shoulder blades away from ears; control eccentric lowering for 2–3 seconds.",
            suggestedFrequency = "2–3 sessions/week",
            limitations = "High relative bodyweight demand requires horizontal row or assisted band scaling for beginners.",
            citation = acsm2026.paperTitle,
            publicationYear = 2026,
            defaultTargetQuantity = 300.0,
            defaultDurationDays = 45L,
            defaultUnitLabel = "reps",
            defaultMeasurementType = MeasurementType.REPETITIONS,
            targetBodyZones = listOf(BodyZone.UPPER_BACK, BodyZone.BICEPS, BodyZone.FOREARMS, BodyZone.SHOULDERS),
            evidenceReferences = listOf(acsm2026, acsm2009)
        ),
        TechniqueItem(
            id = "tech-antagonist-supersets",
            title = "Agonist-Antagonist Supersets (Push + Pull)",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            summary = "Pair opposing movements back-to-back (e.g., 12 Push-ups -> 30s rest -> 10 Inverted Rows) before resting.",
            expectedBenefit = "Cuts total session time substantially while matching traditional straight sets for strength and hypertrophy.",
            safeInstructions = "Use opposing muscle groups (chest/back, biceps/triceps, quads/hamstrings) to avoid sharp volume drops.",
            suggestedFrequency = "2–3 sessions/week",
            limitations = "Increases acute breathing demand and RPE; same-muscle supersets reduce total volume load (Zhang 2025).",
            citation = "${supersetZhang2025.authors}, Sports Med",
            publicationYear = 2025,
            defaultTargetQuantity = 24.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            targetBodyZones = listOf(BodyZone.CHEST, BodyZone.UPPER_BACK, BodyZone.BICEPS, BodyZone.TRICEPS),
            evidenceReferences = listOf(supersetZhang2025, acsm2026),
            protocolSpec = TrainingProtocolSpec(
                id = "proto-superset",
                rounds = 4,
                isLadder = false,
                exercises = listOf(
                    ProtocolExercise("Push-ups", 12, 12),
                    ProtocolExercise("Inverted Rows", 10, 10)
                ),
                restSecondsBetweenRounds = 90,
                restGuidance = "Minimal transition between pair; 90s after each round"
            )
        ),
        TechniqueItem(
            id = "tech-drop-sets",
            title = "Mechanical / Load Drop Sets",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.STRENGTH,
            evidenceTier = EvidenceTier.MODERATE_EVIDENCE,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            summary = "Complete a hard set, immediately reduce load 20–30% (or step down bodyweight leverage, e.g., floor -> incline push-ups), and continue.",
            expectedBenefit = "Time-efficient hypertrophy option achieving comparable growth to straight sets in half to one-third the time.",
            safeInstructions = "Limit to 1–2 drop exercises at the end of a workout; keep strict form and avoid sloppy momentum.",
            suggestedFrequency = "1–2 finishers/week",
            limitations = "Significantly raises acute RPE and fatigue (Havers 2026); NOT superior to volume-matched traditional sets.",
            citation = "${dropSetHavers2026.authors}, Sports Med Open",
            publicationYear = 2026,
            defaultTargetQuantity = 16.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            targetBodyZones = listOf(BodyZone.CHEST, BodyZone.SHOULDERS, BodyZone.BICEPS, BodyZone.TRICEPS),
            evidenceReferences = listOf(dropSetHavers2026, pyramidAngleri2017)
        ),
        TechniqueItem(
            id = "tech-circuit-conditioning",
            title = "Full-Body Resistance Circuit",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.ENDURANCE,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Rotate cleanly through 4–5 multi-joint bodyweight/dumbbell stations (Squats, Push-ups, Rows, Glute Bridges, Planks) with short transitions.",
            expectedBenefit = "Improves VO2max (+6.3%), lean mass retention, and general muscular endurance simultaneously (Ramos-Campo 2021).",
            safeInstructions = "Scale reps per station so technique stays crisp across all rounds; rest 60–90s between full circuits.",
            suggestedFrequency = "2–3 sessions/week",
            limitations = "Short inter-station rest trades away peak maximal strength gains compared to heavy straight-set lifting.",
            citation = "${circuitRamos2021.authors}, Biology",
            publicationYear = 2021,
            defaultTargetQuantity = 15.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            targetBodyZones = listOf(BodyZone.QUADRICEPS, BodyZone.GLUTES, BodyZone.CHEST, BodyZone.UPPER_BACK, BodyZone.ABS),
            evidenceReferences = listOf(circuitRamos2021, who2020),
            protocolSpec = TrainingProtocolSpec(
                id = "proto-circuit-5",
                rounds = 3,
                isLadder = false,
                exercises = listOf(
                    ProtocolExercise("Squats", 15, 15),
                    ProtocolExercise("Push-ups", 10, 10),
                    ProtocolExercise("Inverted Rows", 10, 10),
                    ProtocolExercise("Glute Bridges", 15, 15)
                ),
                restSecondsBetweenRounds = 75,
                restGuidance = "15s between stations, 75s between full circuit rounds"
            )
        ),
        TechniqueItem(
            id = "tech-beginner-foundation",
            title = "Beginner Low-Impact Strength Foundation (Wall Push-ups + Box Squats)",
            category = ActivityCategory.STRENGTH,
            techniqueCategory = TechniqueCategory.BEGINNER,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.BEGINNER,
            summary = "Gentle, joint-friendly entry routine using wall/incline push-ups, chair-assisted squats, and glute bridges.",
            expectedBenefit = "Builds tendon tolerance, movement confidence, and baseline strength safely without excessive soreness.",
            safeInstructions = "Focus on smooth tempo (2s down, 1s pause) well short of exhaustion; leave 3+ reps in reserve.",
            suggestedFrequency = "2–3 non-consecutive days/week",
            limitations = "Once 3x15 feels easy, progress to standard bodyweight leverage or resistance to keep adapting.",
            citation = "${who2020.authors} (2020); ${squatTakai2013.authors} (2013)",
            publicationYear = 2020,
            defaultTargetQuantity = 12.0,
            defaultDurationDays = 28L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            targetBodyZones = listOf(BodyZone.CHEST, BodyZone.QUADRICEPS, BodyZone.GLUTES),
            evidenceReferences = listOf(who2020, squatTakai2013),
            protocolSpec = TrainingProtocolSpec(
                id = "proto-beginner-3",
                rounds = 3,
                isLadder = false,
                exercises = listOf(
                    ProtocolExercise("Wall / Incline Push-ups", 10, 10),
                    ProtocolExercise("Assisted Squats", 12, 12),
                    ProtocolExercise("Glute Bridges", 12, 12)
                ),
                restSecondsBetweenRounds = 60,
                restGuidance = "60–90s rest between rounds"
            )
        ),
        TechniqueItem(
            id = "tech-dynamic-mobility",
            title = "Full-ROM Hip, Shoulder, Spine & Ankle Mobility",
            category = ActivityCategory.MOBILITY_FLEXIBILITY,
            techniqueCategory = TechniqueCategory.MOBILITY,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.BEGINNER,
            summary = "Controlled articular rotations, hip 90/90 transitions, thoracic openers, and loaded full-ROM stretches.",
            expectedBenefit = "Improves chronic joint range of motion and movement comfort without heavy neuromuscular fatigue.",
            safeInstructions = "Stay within pain-free ranges; combine dynamic drills before training and gentle static holds after or on rest days.",
            suggestedFrequency = "4–7 sessions/week (10–15 min)",
            limitations = "Expert consensus (Warneke 2025) confirms stretching does NOT speed acute recovery, build muscle, or prevent all injuries on its own.",
            citation = "${mobilityAlizadeh2023.authors} (2023); ${stretchWarneke2025.authors} (2025)",
            publicationYear = 2025,
            defaultTargetQuantity = 30.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            targetBodyZones = listOf(BodyZone.SHOULDERS, BodyZone.LOWER_BACK, BodyZone.GLUTES, BodyZone.HAMSTRINGS, BodyZone.CALVES),
            evidenceReferences = listOf(mobilityAlizadeh2023, stretchWarneke2025)
        ),
        TechniqueItem(
            id = "tech-daily-steps",
            title = "Progressive Daily Step Volume & Running Intervals",
            category = ActivityCategory.WALKING_CARDIO,
            techniqueCategory = TechniqueCategory.ENDURANCE,
            evidenceTier = EvidenceTier.STRONG_EVIDENCE,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Build daily brisk walking (6,000–10,000+ steps) and optional beginner run/walk intervals gradually.",
            expectedBenefit = "Strong epidemiological evidence for cardiometabolic health, aerobic capacity, and mood.",
            safeInstructions = "Increase weekly distance/step baseline by <=10–15% per week to respect shin/calf connective tissues.",
            suggestedFrequency = "Daily walking; 2–3 interval days if running",
            limitations = "Walking steps support general endurance and should not be misread as heavy strength overload on upper/lower muscle groups.",
            citation = "${who2020.authors}, Br J Sports Med",
            publicationYear = 2020,
            defaultTargetQuantity = 240_000.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "steps",
            defaultMeasurementType = MeasurementType.STEPS,
            targetBodyZones = listOf(BodyZone.CALVES, BodyZone.QUADRICEPS, BodyZone.HAMSTRINGS),
            evidenceReferences = listOf(who2020)
        ),
        TechniqueItem(
            id = "tech-chess-deliberate",
            title = "Deliberate Rapid Chess & Post-Game Review",
            category = ActivityCategory.COGNITIVE_CHESS,
            techniqueCategory = TechniqueCategory.COGNITIVE_COORDINATION,
            evidenceTier = EvidenceTier.EXPERIMENTAL_PERSONAL,
            experienceLevel = ExperienceLevel.ALL_LEVELS,
            summary = "Focused 10–15 min rapid games followed by reviewing 2–3 critical tactical moments.",
            expectedBenefit = "Develops pattern recognition and impulse discipline within chess.",
            safeInstructions = "Limit to intentional sessions in Quest Board rather than bullet bingeing.",
            suggestedFrequency = "3–5 games/week",
            limitations = "Near-transfer only: builds chess calculation skill, not generalized IQ.",
            citation = "Simons DJ et al., Psychol Sci Public Interest (2016)",
            publicationYear = 2016,
            defaultTargetQuantity = 20.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS
        ),
        TechniqueItem(
            id = "tech-non-dominant-hand",
            title = "Non-Dominant-Hand Coordination Practice",
            category = ActivityCategory.COORDINATION,
            techniqueCategory = TechniqueCategory.COGNITIVE_COORDINATION,
            evidenceTier = EvidenceTier.EXPERIMENTAL_PERSONAL,
            experienceLevel = ExperienceLevel.BEGINNER,
            summary = "Perform safe routine actions (brushing teeth, slow writing) with your non-dominant hand.",
            expectedBenefit = "Builds bilateral motor coordination and deliberate mindfulness.",
            safeInstructions = "Use strictly for safe low-risk daily tasks; never with sharp tools or heavy loads.",
            suggestedFrequency = "Daily 2–5 min",
            limitations = "Personal coordination quest only—improves practiced motor dexterity, not proven as a general intelligence booster.",
            citation = "Task-Specific Motor Practice Principle (Simons et al., 2016)",
            publicationYear = 2016,
            defaultTargetQuantity = 30.0,
            defaultDurationDays = 30L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS
        ),
        TechniqueItem(
            id = "tech-facial-conditioning",
            title = "Guided Facial Muscle Conditioning",
            category = ActivityCategory.FACIAL_EXERCISE,
            techniqueCategory = TechniqueCategory.BEGINNER,
            evidenceTier = EvidenceTier.PROMISING_LIMITED,
            experienceLevel = ExperienceLevel.BEGINNER,
            summary = "Gentle, controlled facial resistance exercises performed slowly without jaw clenching.",
            expectedBenefit = "Limited early research suggests modest subjective/clinician-rated cheek fullness improvements over multi-month adherence.",
            safeInstructions = "Perform gently without pulling skin excessively or grinding teeth. Stop if TMJ/jaw discomfort occurs.",
            suggestedFrequency = "3–5 short sessions/week",
            limitations = "Promising but limited evidence (small non-randomized cohort, high dropout); exercises do not alter bone structure or guarantee aesthetic changes.",
            citation = "Alam M et al., JAMA Dermatol (2018)",
            publicationYear = 2018,
            defaultTargetQuantity = 50.0,
            defaultDurationDays = 60L,
            defaultUnitLabel = "sessions",
            defaultMeasurementType = MeasurementType.SESSIONS,
            evidenceReferences = listOf(
                EvidenceReference(
                    paperTitle = "Association of Facial Exercise With the Appearance of Aging",
                    authors = "Alam M, Walter AJ, Geisler A, et al.",
                    publicationDate = "2018-03-01",
                    doiOrPmid = "doi:10.1001/jamadermatol.2017.5142 / PMID:29299598",
                    sourceUrl = "https://pubmed.ncbi.nlm.nih.gov/29299598/",
                    evidenceType = "Small non-randomized single-cohort study (n=27 enrolled, 16 completed)",
                    claimSupported = "Modest improvement in upper/lower cheek fullness ratings after 20 weeks in a small sample.",
                    limitations = "No randomized control group; does not change bone structure."
                )
            )
        )
    )

    override fun observeTechniques(): Flow<List<TechniqueItem>> = flowOf(curatedItems)
}
