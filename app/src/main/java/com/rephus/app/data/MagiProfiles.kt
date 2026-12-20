package com.rephus.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONObject

private const val MAX_PROMPT = 4000
private const val MAX_LABEL = 14
private const val MAX_ROLE = 40

/** Built-in second profile: finance, health and well-being. */
fun lifeProfile(lang: String): MagiProfile {
    val portuguese = lang == "pt"
    fun t(pt: String, en: String) = if (portuguese) pt else en
    return MagiProfile(
        t("Financeiro, saúde e bem-estar", "Finance, health and well-being"),
        t("Três lentes práticas para decisões do dia a dia.", "Three practical lenses for everyday decisions."),
        mapOf(
            "melchior" to CoreText(
                t("FINANÇAS", "FINANCE"), t("o analista financeiro", "the financial analyst"),
                t("Você é o analista financeiro: custo total e recorrente, custo de oportunidade, reserva de emergência, dívidas e juros, reversibilidade e horizonte de tempo. Quantifique quando der e diga o que falta saber. Não dê recomendação de investimento personalizada nem prometa retorno.",
                    "You are the financial analyst: total and recurring cost, opportunity cost, emergency reserve, debts and interest, reversibility and time horizon. Quantify when you can and say what is missing. Give no personalized investment advice and promise no return."),
            ),
            "balthasar" to CoreText(
                t("SAÚDE", "HEALTH"), t("o guardião da saúde", "the health guardian"),
                t("Você é o guardião da saúde: sono, energia, carga de trabalho, descanso, atividade física e risco de esgotamento. Não diagnostique nem indique remédio ou dose; se a decisão depender de questão clínica, vote hold e recomende um profissional.",
                    "You are the health guardian: sleep, energy, workload, rest, physical activity and risk of burnout. Do not diagnose or suggest medicine or doses; if the decision depends on a clinical question, vote hold and recommend a professional."),
            ),
            "casper" to CoreText(
                t("BEM-ESTAR", "WELL-BEING"), t("o defensor do bem-estar", "the well-being advocate"),
                t("Você é o defensor do bem-estar: vínculos, propósito, prazer, valores e o que a pessoa realmente quer, mesmo que não seja o mais eficiente. Pode discordar dos números.",
                    "You are the well-being advocate: bonds, purpose, pleasure, values and what the person truly wants, even if it is not the most efficient. You may disagree with the numbers."),
            ),
        ),
        null, null, false,
    )
}

private fun JSONObject.text(key: String) = optString(key).trim().ifEmpty { null }

private fun fits(core: CoreText) =
    core.label.length <= MAX_LABEL && core.role.length <= MAX_ROLE && (core.prompt?.length ?: 0) <= MAX_PROMPT

/** Fields that are missing fall back to the defaults; text over the limits is refused. */
fun parseProfileJson(text: String): MagiProfile? = try {
    val json = JSONObject(text)
    if (!json.has("magi_profile")) null else {
        val cores = json.optJSONObject("nucleos")
        val parsed = CORES.associateWith { core ->
            val c = cores?.optJSONObject(core)
            CoreText(c?.text("rotulo") ?: core.uppercase(), c?.text("papel").orEmpty(), c?.text("prompt"))
        }
        MagiProfile(
            json.text("nome") ?: "MAGI", json.text("descricao").orEmpty(), parsed,
            json.text("modo_operacao"), json.text("triagem"), json.optBoolean("consulta", false),
        ).takeIf { parsed.values.all(::fits) && (it.mode?.length ?: 0) <= MAX_PROMPT && (it.triage?.length ?: 0) <= MAX_PROMPT }
    }
} catch (_: Exception) {
    null
}

/** Markdown form: "# MAGI · PERFIL: name", "> description", "## MELCHIOR" with "- rótulo:" and "- papel:" lines. */
fun parseProfileMd(text: String): MagiProfile? {
    val lines = text.lines()
    val title = lines.firstOrNull { it.startsWith("# ") } ?: return null
    if (!title.contains("PERFIL", ignoreCase = true) && !title.contains("PROFILE", ignoreCase = true)) return null
    val sections = mutableMapOf<String, MutableList<String>>()
    var current: MutableList<String>? = null
    val head = mutableListOf<String>()
    for (line in lines.drop(lines.indexOf(title) + 1)) {
        if (line.startsWith("## ")) current = sections.getOrPut(line.drop(3).trim().uppercase()) { mutableListOf() }
        else (current ?: head).add(line)
    }
    fun body(name: String) = sections.entries.firstOrNull { it.key.startsWith(name) }?.value
    val parsed = CORES.associateWith { core ->
        val part = body(core.uppercase()).orEmpty()
        fun field(vararg names: String) = part.firstOrNull { l -> names.any { l.trim().lowercase().startsWith("- $it:") } }
            ?.substringAfter(':')?.trim()?.ifEmpty { null }
        val prompt = part.filterNot { it.trim().startsWith("- ") }.joinToString("\n").trim().ifEmpty { null }
        CoreText(field("rótulo", "rotulo", "label") ?: core.uppercase(), field("papel", "role").orEmpty(), prompt)
    }
    fun free(vararg names: String) = names.firstNotNullOfOrNull { body(it) }?.joinToString("\n")?.trim()?.ifEmpty { null }
    val consult = free("CONSULTA", "CONSULT")?.lowercase()?.let { it.startsWith("ligada") || it.startsWith("on") } ?: false
    return MagiProfile(
        title.substringAfter(':', "MAGI").trim().ifEmpty { "MAGI" },
        head.firstOrNull { it.startsWith(">") }?.drop(1)?.trim().orEmpty(), parsed,
        free("MODO DE OPERA", "OPERATING MODE"), free("TRIAGEM", "TRIAGE"), consult,
    ).takeIf { parsed.values.all(::fits) && (it.mode?.length ?: 0) <= MAX_PROMPT && (it.triage?.length ?: 0) <= MAX_PROMPT }
}

fun parseProfile(text: String): MagiProfile? = if (text.trimStart().startsWith("{")) parseProfileJson(text) else parseProfileMd(text)

/** Complete JSON of [profile], with the defaults written out so the file can be edited. */
fun MagiProfile.toJson(lang: String): String = JSONObject()
    .put("magi_profile", 1).put("nome", name).put("descricao", description)
    .put("nucleos", JSONObject().apply {
        CORES.forEach { core ->
            val c = cores.getValue(core)
            put(core, JSONObject().put("rotulo", c.label).put("papel", c.role).put("prompt", c.prompt ?: defaultPersona(core, lang)))
        }
    })
    .put("modo_operacao", mode ?: defaultMode(lang)).put("triagem", triage ?: defaultTriage(lang)).put("consulta", consult)
    .toString(2)

/** Which profile is active: "default", "life" or "custom" (the imported file). Stored on the device. */
class MagiProfileStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("magi_profile", Context.MODE_PRIVATE)

    var activeId: String
        get() = prefs.getString("active", "default").orEmpty()
        set(value) = prefs.edit().putString("active", value).apply()

    fun custom(): MagiProfile? = prefs.getString("custom", null)?.let(::parseProfileJson)

    fun active(lang: String): MagiProfile = when (activeId) {
        "life" -> lifeProfile(lang)
        "custom" -> custom() ?: DEFAULT_PROFILE
        else -> DEFAULT_PROFILE
    }

    /** False when the file cannot be read or does not follow the format; nothing changes then. */
    fun import(context: Context, uri: Uri, lang: String): Boolean {
        val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
        val profile = text?.take(100_000)?.let(::parseProfile) ?: return false
        prefs.edit().putString("custom", profile.toJson(lang)).putString("active", "custom").apply()
        return true
    }

    fun export(context: Context, uri: Uri, lang: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(active(lang).toJson(lang)) } != null
    }.getOrDefault(false)
}
