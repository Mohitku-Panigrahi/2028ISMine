package com.futureme.core.model

import kotlin.math.pow

enum class BodyMapRenderMode(val label: String) {
    MODEL_3D("3D Model"),
    MAP_2D("2D Map")
}

enum class AnatomyCameraPreset(val label: String) {
    FRONT("Front"),
    BACK("Back"),
    LEFT("Left"),
    ZOOM_UPPER("Zoom Upper"),
    RESET("Reset")
}

data class AnatomicalMuscleMeta(
    val id: String,
    val displayName: String,
    val anatomicalRegion: String,
    val workoutZone: BodyZone?
)

object Muscle3dRegistry {
    const val ASSET_PATH = "models/muscles.glb"
    const val ASSET_SHA256 = "410113B471ADE028085DFAA6E557B7BF537046C1D3496C624BD96DCFBA5EC88E"
    const val SOURCE_REPO = "https://github.com/organui/muscles-3d"
    const val SOURCE_COMMIT = "cedb2fa6c2d6fb5fad7de5a364e1189177c1a9e7"
    const val UPSTREAM_MIRROR_COMMIT = "f0eeb6e843380cfe6b83797cf8c3e1af74de5e61"
    const val ATTRIBUTION_CREDIT = "BodyParts3D, © The Database Center for Life Science licensed under CC Attribution-Share Alike 2.1 Japan."
    const val LICENSE_URL = "https://creativecommons.org/licenses/by-sa/2.1/jp/deed.en"
    const val LIMITATIONS_NOTE = "177 structures (BodyParts3D 3.0 adult male reference, left/right merged, bones/skin/fascia omitted). Educational view only."

    /**
     * World-space half-extent (meters) from organui/muscles-3d manifest.json.
     * Prevents Filament KHR_mesh_quantization SHORT-accessor unnormalized bounding boxes (~42,445) from shrinking the model.
     */
    const val MANIFEST_WORLD_HALF_EXTENT_METERS = 3.30f

    val allStructures: List<AnatomicalMuscleMeta> = listOf(
        AnatomicalMuscleMeta("frontalis", "Frontalis", "Face and scalp", null),
        AnatomicalMuscleMeta("occipitalis", "Occipitalis", "Face and scalp", null),
        AnatomicalMuscleMeta("epicranial-aponeurosis", "Epicranial aponeurosis", "Face and scalp", null),
        AnatomicalMuscleMeta("temporoparietalis", "Temporoparietalis", "Face and scalp", null),
        AnatomicalMuscleMeta("orbicularis-oculi", "Orbicularis oculi", "Face and scalp", null),
        AnatomicalMuscleMeta("corrugator-supercilii", "Corrugator supercilii", "Face and scalp", null),
        AnatomicalMuscleMeta("procerus", "Procerus", "Face and scalp", null),
        AnatomicalMuscleMeta("nasalis", "Nasalis", "Face and scalp", null),
        AnatomicalMuscleMeta("depressor-septi-nasi", "Depressor septi nasi", "Face and scalp", null),
        AnatomicalMuscleMeta("levator-labii-superioris-alaeque-nasi", "Levator labii superioris alaeque nasi", "Face and scalp", null),
        AnatomicalMuscleMeta("levator-labii-superioris", "Levator labii superioris", "Face and scalp", null),
        AnatomicalMuscleMeta("zygomaticus-minor", "Zygomaticus minor", "Face and scalp", null),
        AnatomicalMuscleMeta("zygomaticus-major", "Zygomaticus major", "Face and scalp", null),
        AnatomicalMuscleMeta("levator-anguli-oris", "Levator anguli oris", "Face and scalp", null),
        AnatomicalMuscleMeta("risorius", "Risorius", "Face and scalp", null),
        AnatomicalMuscleMeta("orbicularis-oris", "Orbicularis oris", "Face and scalp", null),
        AnatomicalMuscleMeta("buccinator", "Buccinator", "Face and scalp", null),
        AnatomicalMuscleMeta("depressor-anguli-oris", "Depressor anguli oris", "Face and scalp", null),
        AnatomicalMuscleMeta("depressor-labii-inferioris", "Depressor labii inferioris", "Face and scalp", null),
        AnatomicalMuscleMeta("mentalis", "Mentalis", "Face and scalp", null),
        AnatomicalMuscleMeta("masseter", "Masseter", "Chewing", null),
        AnatomicalMuscleMeta("temporalis", "Temporalis", "Chewing", null),
        AnatomicalMuscleMeta("medial-pterygoid", "Medial pterygoid", "Chewing", null),
        AnatomicalMuscleMeta("lateral-pterygoid", "Lateral pterygoid", "Chewing", null),
        AnatomicalMuscleMeta("platysma", "Platysma", "Neck", null),
        AnatomicalMuscleMeta("sternocleidomastoid", "Sternocleidomastoid", "Neck", null),
        AnatomicalMuscleMeta("digastric", "Digastric", "Neck", null),
        AnatomicalMuscleMeta("stylohyoid", "Stylohyoid", "Neck", null),
        AnatomicalMuscleMeta("mylohyoid", "Mylohyoid", "Neck", null),
        AnatomicalMuscleMeta("geniohyoid", "Geniohyoid", "Neck", null),
        AnatomicalMuscleMeta("sternohyoid", "Sternohyoid", "Neck", null),
        AnatomicalMuscleMeta("omohyoid", "Omohyoid", "Neck", null),
        AnatomicalMuscleMeta("sternothyroid", "Sternothyroid", "Neck", null),
        AnatomicalMuscleMeta("thyrohyoid", "Thyrohyoid", "Neck", null),
        AnatomicalMuscleMeta("scalenus-anterior", "Scalenus anterior", "Neck", null),
        AnatomicalMuscleMeta("scalenus-medius", "Scalenus medius", "Neck", null),
        AnatomicalMuscleMeta("scalenus-posterior", "Scalenus posterior", "Neck", null),
        AnatomicalMuscleMeta("longus-colli", "Longus colli", "Neck", null),
        AnatomicalMuscleMeta("longus-capitis", "Longus capitis", "Neck", null),
        AnatomicalMuscleMeta("rectus-capitis-anterior", "Rectus capitis anterior", "Neck", null),
        AnatomicalMuscleMeta("rectus-capitis-lateralis", "Rectus capitis lateralis", "Neck", null),
        AnatomicalMuscleMeta("trapezius", "Trapezius", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("latissimus-dorsi", "Latissimus dorsi", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("levator-scapulae", "Levator scapulae", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("rhomboid-major", "Rhomboid major", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("rhomboid-minor", "Rhomboid minor", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("serratus-posterior-superior", "Serratus posterior superior", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("serratus-posterior-inferior", "Serratus posterior inferior", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("splenius-capitis", "Splenius capitis", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("splenius-cervicis", "Splenius cervicis", "Back", BodyZone.UPPER_BACK),
        AnatomicalMuscleMeta("iliocostalis", "Iliocostalis", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("longissimus", "Longissimus", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("spinalis", "Spinalis", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("semispinalis", "Semispinalis", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("multifidus", "Multifidus", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("rotatores", "Rotatores", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("interspinales", "Interspinales", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("intertransversarii", "Intertransversarii", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("levatores-costarum", "Levatores costarum", "Back", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("rectus-capitis-posterior-major", "Rectus capitis posterior major", "Back", null),
        AnatomicalMuscleMeta("rectus-capitis-posterior-minor", "Rectus capitis posterior minor", "Back", null),
        AnatomicalMuscleMeta("obliquus-capitis-superior", "Obliquus capitis superior", "Back", null),
        AnatomicalMuscleMeta("obliquus-capitis-inferior", "Obliquus capitis inferior", "Back", null),
        AnatomicalMuscleMeta("pectoralis-major", "Pectoralis major", "Chest", BodyZone.CHEST),
        AnatomicalMuscleMeta("pectoralis-minor", "Pectoralis minor", "Chest", BodyZone.CHEST),
        AnatomicalMuscleMeta("subclavius", "Subclavius", "Chest", BodyZone.CHEST),
        AnatomicalMuscleMeta("serratus-anterior", "Serratus anterior", "Chest", BodyZone.CHEST),
        AnatomicalMuscleMeta("external-intercostals", "External intercostals", "Chest", null),
        AnatomicalMuscleMeta("internal-intercostals", "Internal intercostals", "Chest", null),
        AnatomicalMuscleMeta("innermost-intercostals", "Innermost intercostals", "Chest", null),
        AnatomicalMuscleMeta("transversus-thoracis", "Transversus thoracis", "Chest", null),
        AnatomicalMuscleMeta("diaphragm", "Diaphragm", "Chest", null),
        AnatomicalMuscleMeta("rectus-abdominis", "Rectus abdominis", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("pyramidalis", "Pyramidalis", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("linea-alba", "Linea alba", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("external-oblique", "External oblique", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("internal-oblique", "Internal oblique", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("transversus-abdominis", "Transversus abdominis", "Abdomen", BodyZone.ABS),
        AnatomicalMuscleMeta("quadratus-lumborum", "Quadratus lumborum", "Abdomen", BodyZone.LOWER_BACK),
        AnatomicalMuscleMeta("pubococcygeus", "Pubococcygeus", "Pelvic floor", null),
        AnatomicalMuscleMeta("puborectalis", "Puborectalis", "Pelvic floor", null),
        AnatomicalMuscleMeta("iliococcygeus", "Iliococcygeus", "Pelvic floor", null),
        AnatomicalMuscleMeta("coccygeus", "Coccygeus", "Pelvic floor", null),
        AnatomicalMuscleMeta("external-anal-sphincter", "External anal sphincter", "Pelvic floor", null),
        AnatomicalMuscleMeta("deltoid", "Deltoid", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("supraspinatus", "Supraspinatus", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("infraspinatus", "Infraspinatus", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("teres-minor", "Teres minor", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("teres-major", "Teres major", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("subscapularis", "Subscapularis", "Shoulder", BodyZone.SHOULDERS),
        AnatomicalMuscleMeta("biceps-brachii", "Biceps brachii", "Upper arm", BodyZone.BICEPS),
        AnatomicalMuscleMeta("brachialis", "Brachialis", "Upper arm", BodyZone.BICEPS),
        AnatomicalMuscleMeta("coracobrachialis", "Coracobrachialis", "Upper arm", BodyZone.BICEPS),
        AnatomicalMuscleMeta("triceps-brachii", "Triceps brachii", "Upper arm", BodyZone.TRICEPS),
        AnatomicalMuscleMeta("anconeus", "Anconeus", "Upper arm", BodyZone.TRICEPS),
        AnatomicalMuscleMeta("brachioradialis", "Brachioradialis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("pronator-teres", "Pronator teres", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("flexor-carpi-radialis", "Flexor carpi radialis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("palmaris-longus", "Palmaris longus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("flexor-carpi-ulnaris", "Flexor carpi ulnaris", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("flexor-digitorum-superficialis", "Flexor digitorum superficialis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("flexor-digitorum-profundus", "Flexor digitorum profundus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("flexor-pollicis-longus", "Flexor pollicis longus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("pronator-quadratus", "Pronator quadratus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("supinator", "Supinator", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-carpi-radialis-longus", "Extensor carpi radialis longus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-carpi-radialis-brevis", "Extensor carpi radialis brevis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-digitorum", "Extensor digitorum", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-digiti-minimi", "Extensor digiti minimi", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-carpi-ulnaris", "Extensor carpi ulnaris", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("abductor-pollicis-longus", "Abductor pollicis longus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-pollicis-brevis", "Extensor pollicis brevis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-pollicis-longus", "Extensor pollicis longus", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("extensor-indicis", "Extensor indicis", "Forearm", BodyZone.FOREARMS),
        AnatomicalMuscleMeta("abductor-pollicis-brevis", "Abductor pollicis brevis", "Hand", null),
        AnatomicalMuscleMeta("flexor-pollicis-brevis", "Flexor pollicis brevis", "Hand", null),
        AnatomicalMuscleMeta("opponens-pollicis", "Opponens pollicis", "Hand", null),
        AnatomicalMuscleMeta("adductor-pollicis", "Adductor pollicis", "Hand", null),
        AnatomicalMuscleMeta("abductor-digiti-minimi-hand", "Abductor digiti minimi (hand)", "Hand", null),
        AnatomicalMuscleMeta("flexor-digiti-minimi-brevis-hand", "Flexor digiti minimi brevis (hand)", "Hand", null),
        AnatomicalMuscleMeta("opponens-digiti-minimi-hand", "Opponens digiti minimi (hand)", "Hand", null),
        AnatomicalMuscleMeta("lumbricals-hand", "Lumbricals (hand)", "Hand", null),
        AnatomicalMuscleMeta("palmar-interossei", "Palmar interossei", "Hand", null),
        AnatomicalMuscleMeta("dorsal-interossei-hand", "Dorsal interossei (hand)", "Hand", null),
        AnatomicalMuscleMeta("iliacus", "Iliacus", "Hip", null),
        AnatomicalMuscleMeta("psoas-major", "Psoas major", "Hip", null),
        AnatomicalMuscleMeta("gluteus-maximus", "Gluteus maximus", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("gluteus-medius", "Gluteus medius", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("gluteus-minimus", "Gluteus minimus", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("tensor-fasciae-latae", "Tensor fasciae latae", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("piriformis", "Piriformis", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("gemellus-superior", "Gemellus superior", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("obturator-internus", "Obturator internus", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("gemellus-inferior", "Gemellus inferior", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("quadratus-femoris", "Quadratus femoris", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("obturator-externus", "Obturator externus", "Hip", BodyZone.GLUTES),
        AnatomicalMuscleMeta("sartorius", "Sartorius", "Thigh", BodyZone.QUADRICEPS),
        AnatomicalMuscleMeta("rectus-femoris", "Rectus femoris", "Thigh", BodyZone.QUADRICEPS),
        AnatomicalMuscleMeta("vastus-lateralis", "Vastus lateralis", "Thigh", BodyZone.QUADRICEPS),
        AnatomicalMuscleMeta("vastus-medialis", "Vastus medialis", "Thigh", BodyZone.QUADRICEPS),
        AnatomicalMuscleMeta("vastus-intermedius", "Vastus intermedius", "Thigh", BodyZone.QUADRICEPS),
        AnatomicalMuscleMeta("pectineus", "Pectineus", "Thigh", null),
        AnatomicalMuscleMeta("adductor-longus", "Adductor longus", "Thigh", null),
        AnatomicalMuscleMeta("adductor-brevis", "Adductor brevis", "Thigh", null),
        AnatomicalMuscleMeta("adductor-magnus", "Adductor magnus", "Thigh", null),
        AnatomicalMuscleMeta("adductor-minimus", "Adductor minimus", "Thigh", null),
        AnatomicalMuscleMeta("gracilis", "Gracilis", "Thigh", null),
        AnatomicalMuscleMeta("biceps-femoris", "Biceps femoris", "Thigh", BodyZone.HAMSTRINGS),
        AnatomicalMuscleMeta("semitendinosus", "Semitendinosus", "Thigh", BodyZone.HAMSTRINGS),
        AnatomicalMuscleMeta("semimembranosus", "Semimembranosus", "Thigh", BodyZone.HAMSTRINGS),
        AnatomicalMuscleMeta("tibialis-anterior", "Tibialis anterior", "Lower leg", null),
        AnatomicalMuscleMeta("extensor-hallucis-longus", "Extensor hallucis longus", "Lower leg", null),
        AnatomicalMuscleMeta("extensor-digitorum-longus", "Extensor digitorum longus", "Lower leg", null),
        AnatomicalMuscleMeta("fibularis-tertius", "Fibularis tertius", "Lower leg", null),
        AnatomicalMuscleMeta("fibularis-longus", "Fibularis longus", "Lower leg", null),
        AnatomicalMuscleMeta("fibularis-brevis", "Fibularis brevis", "Lower leg", null),
        AnatomicalMuscleMeta("gastrocnemius", "Gastrocnemius", "Lower leg", BodyZone.CALVES),
        AnatomicalMuscleMeta("soleus", "Soleus", "Lower leg", BodyZone.CALVES),
        AnatomicalMuscleMeta("plantaris", "Plantaris", "Lower leg", BodyZone.CALVES),
        AnatomicalMuscleMeta("calcaneal-tendon", "Calcaneal (Achilles) tendon", "Lower leg", BodyZone.CALVES),
        AnatomicalMuscleMeta("popliteus", "Popliteus", "Lower leg", null),
        AnatomicalMuscleMeta("flexor-digitorum-longus", "Flexor digitorum longus", "Lower leg", null),
        AnatomicalMuscleMeta("flexor-hallucis-longus", "Flexor hallucis longus", "Lower leg", null),
        AnatomicalMuscleMeta("tibialis-posterior", "Tibialis posterior", "Lower leg", null),
        AnatomicalMuscleMeta("extensor-digitorum-brevis", "Extensor digitorum brevis", "Foot", null),
        AnatomicalMuscleMeta("extensor-hallucis-brevis", "Extensor hallucis brevis", "Foot", null),
        AnatomicalMuscleMeta("abductor-hallucis", "Abductor hallucis", "Foot", null),
        AnatomicalMuscleMeta("flexor-digitorum-brevis", "Flexor digitorum brevis", "Foot", null),
        AnatomicalMuscleMeta("abductor-digiti-minimi-foot", "Abductor digiti minimi (foot)", "Foot", null),
        AnatomicalMuscleMeta("quadratus-plantae", "Quadratus plantae", "Foot", null),
        AnatomicalMuscleMeta("lumbricals-foot", "Lumbricals (foot)", "Foot", null),
        AnatomicalMuscleMeta("flexor-hallucis-brevis", "Flexor hallucis brevis", "Foot", null),
        AnatomicalMuscleMeta("adductor-hallucis", "Adductor hallucis", "Foot", null),
        AnatomicalMuscleMeta("flexor-digiti-minimi-brevis-foot", "Flexor digiti minimi brevis (foot)", "Foot", null),
        AnatomicalMuscleMeta("opponens-digiti-minimi-foot", "Opponens digiti minimi (foot)", "Foot", null),
        AnatomicalMuscleMeta("plantar-interossei", "Plantar interossei", "Foot", null),
        AnatomicalMuscleMeta("dorsal-interossei-foot", "Dorsal interossei (foot)", "Foot", null)
    )

    val byId: Map<String, AnatomicalMuscleMeta> = allStructures.associateBy { it.id }
    val regions: List<String> = allStructures.map { it.anatomicalRegion }.distinct()

    fun musclesForZone(zone: BodyZone): List<AnatomicalMuscleMeta> =
        allStructures.filter { it.workoutZone == zone }

    fun mapStructureToBodyZone(id: String): BodyZone? = byId[id]?.workoutZone

    fun isDefaultFrontZone(zone: BodyZone): Boolean = when (zone) {
        BodyZone.CHEST, BodyZone.SHOULDERS, BodyZone.BICEPS, BodyZone.FOREARMS, BodyZone.ABS, BodyZone.QUADRICEPS -> true
        BodyZone.TRICEPS, BodyZone.UPPER_BACK, BodyZone.LOWER_BACK, BodyZone.GLUTES, BodyZone.HAMSTRINGS, BodyZone.CALVES -> false
    }

    fun srgbToLinearRgb(r: Float, g: Float, b: Float): FloatArray = floatArrayOf(
        r.coerceIn(0f, 1f).toDouble().pow(2.2).toFloat(),
        g.coerceIn(0f, 1f).toDouble().pow(2.2).toFloat(),
        b.coerceIn(0f, 1f).toDouble().pow(2.2).toFloat()
    )
}