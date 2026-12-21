package io.github.jeysi2405.metery.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class MeteryStore(private val context: Context) {
    private val dataFile = File(context.filesDir, "metery_data.json")
    private val photosDir = File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    fun load(): MeteryState {
        if (!dataFile.exists()) {
            val demo = Seeds.demoState()
            save(demo)
            return demo
        }
        return try {
            fromJson(dataFile.readText())
        } catch (_: Exception) {
            val demo = Seeds.demoState()
            save(demo)
            demo
        }
    }

    fun save(state: MeteryState) {
        val tmp = File(context.filesDir, "metery_data.json.tmp")
        tmp.writeText(toJson(state))
        tmp.renameTo(dataFile)
    }

    fun exportJson(state: MeteryState): String = toJson(state)

    fun importJson(raw: String): MeteryState {
        val parsed = fromJson(raw)
        save(parsed)
        return parsed
    }

    fun savePhotoFromBitmap(bitmap: Bitmap): String {
        val fileName = "${Seeds.newId("photo")}.jpg"
        val outFile = File(photosDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 78, fos)
        }
        return fileName
    }

    fun savePhotoFromUri(uri: Uri): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val bmp = BitmapFactory.decodeStream(input)
            input.close()
            if (bmp == null) return null
            val maxW = 1024
            val scaled = if (bmp.width > maxW) {
                val h = (bmp.height * maxW) / bmp.width
                Bitmap.createScaledBitmap(bmp, maxW, h, true)
            } else {
                bmp
            }
            val name = savePhotoFromBitmap(scaled)
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
            name
        } catch (_: Exception) {
            null
        }
    }

    fun photoFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val f = File(photosDir, fileName)
        return if (f.exists()) f else null
    }

    fun deletePhoto(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        File(photosDir, fileName).delete()
    }

    fun clearAllPhotos() {
        photosDir.listFiles()?.forEach { it.delete() }
    }

    private fun toJson(state: MeteryState): String {
        val root = JSONObject()
        root.put("app", "metery")
        root.put("version", 1)

        root.put("meters", JSONArray().apply {
            state.meters.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("label", m.label)
                    put("providerSlug", m.providerSlug)
                    put("utilityType", m.utilityType.name.lowercase())
                    put("billingCutoffDay", m.billingCutoffDay)
                    put("hasSewerConnection", m.hasSewerConnection)
                    put("isLifelineEligible", m.isLifelineEligible)
                    put("isSubmeter", m.isSubmeter)
                    if (m.customRateOverride != null) put("customRateOverride", m.customRateOverride)
                })
            }
        })

        root.put("readings", JSONArray().apply {
            state.readings.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("meterId", r.meterId)
                    put("readingValue", r.readingValue)
                    put("readingDateMillis", r.readingDateMillis)
                    if (r.photoFileName != null) put("photoFileName", r.photoFileName)
                    put("notes", r.notes)
                })
            }
        })

        root.put("appliances", JSONArray().apply {
            state.appliances.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("wattage", a.wattage)
                    put("avgHoursPerDay", a.avgHoursPerDay)
                    put("quantity", a.quantity)
                })
            }
        })

        root.put("rateSchedules", JSONArray().apply {
            state.rateSchedules.forEach { rs ->
                put(JSONObject().apply {
                    put("id", rs.id)
                    put("providerSlug", rs.providerSlug)
                    put("providerName", rs.providerName)
                    put("utilityType", rs.utilityType.name.lowercase())
                    put("effectiveLabel", rs.effectiveLabel)
                    put("vatPercent", rs.vatPercent)
                    if (rs.headlineRate != null) put("headlineRate", rs.headlineRate)
                    put("isOverride", rs.isOverride)
                    put("brackets", JSONArray().apply {
                        rs.brackets.forEach { b ->
                            put(JSONObject().apply {
                                put("id", b.id)
                                put("bracketGroup", b.bracketGroup)
                                put("minUsage", b.minUsage)
                                if (b.maxUsage != null) put("maxUsage", b.maxUsage)
                                put("chargeMode", b.chargeMode.name.lowercase())
                                put("rate", b.rate)
                            })
                        }
                    })
                    put("components", JSONArray().apply {
                        rs.components.forEach { c ->
                            put(JSONObject().apply {
                                put("id", c.id)
                                put("code", c.code)
                                put("label", c.label)
                                put("calcMethod", c.calcMethod.name.lowercase())
                                put("rateValue", c.rateValue)
                                put("isVatable", c.isVatable)
                                if (c.conditionFlag != null) put("conditionFlag", c.conditionFlag)
                            })
                        }
                    })
                })
            }
        })

        return root.toString(2)
    }

    private fun fromJson(raw: String): MeteryState {
        val root = JSONObject(raw)
        val meters = mutableListOf<Meter>()
        val metersArr = root.optJSONArray("meters") ?: JSONArray()
        for (i in 0 until metersArr.length()) {
            val o = metersArr.getJSONObject(i)
            meters += Meter(
                id = o.getString("id"),
                label = o.getString("label"),
                providerSlug = o.getString("providerSlug"),
                utilityType = UtilityType.fromString(o.optString("utilityType")),
                billingCutoffDay = o.optInt("billingCutoffDay", 15).coerceIn(1, 28),
                hasSewerConnection = o.optBoolean("hasSewerConnection", false),
                isLifelineEligible = o.optBoolean("isLifelineEligible", false),
                isSubmeter = o.optBoolean("isSubmeter", false),
                customRateOverride = if (o.has("customRateOverride") && !o.isNull("customRateOverride")) o.getDouble("customRateOverride") else null
            )
        }

        val readings = mutableListOf<MeterReading>()
        val readingsArr = root.optJSONArray("readings") ?: JSONArray()
        for (i in 0 until readingsArr.length()) {
            val o = readingsArr.getJSONObject(i)
            readings += MeterReading(
                id = o.getString("id"),
                meterId = o.getString("meterId"),
                readingValue = o.getDouble("readingValue"),
                readingDateMillis = o.optLong("readingDateMillis", System.currentTimeMillis()),
                photoFileName = if (o.has("photoFileName") && !o.isNull("photoFileName")) o.getString("photoFileName") else null,
                notes = o.optString("notes", "")
            )
        }

        val appliances = mutableListOf<Appliance>()
        val appArr = root.optJSONArray("appliances") ?: JSONArray()
        for (i in 0 until appArr.length()) {
            val o = appArr.getJSONObject(i)
            appliances += Appliance(
                id = o.getString("id"),
                name = o.getString("name"),
                wattage = o.optInt("wattage", 0),
                avgHoursPerDay = o.optDouble("avgHoursPerDay", 1.0),
                quantity = o.optInt("quantity", 1)
            )
        }

        val schedules = mutableListOf<RateSchedule>()
        val schedArr = root.optJSONArray("rateSchedules")
        if (schedArr != null && schedArr.length() > 0) {
            for (i in 0 until schedArr.length()) {
                val o = schedArr.getJSONObject(i)
                val brackets = mutableListOf<RateBracket>()
                val bArr = o.optJSONArray("brackets") ?: JSONArray()
                for (j in 0 until bArr.length()) {
                    val b = bArr.getJSONObject(j)
                    brackets += RateBracket(
                        id = b.getString("id"),
                        bracketGroup = b.optString("bracketGroup", "basic"),
                        minUsage = b.optDouble("minUsage", 0.0),
                        maxUsage = if (b.has("maxUsage") && !b.isNull("maxUsage")) b.getDouble("maxUsage") else null,
                        chargeMode = BracketChargeMode.fromString(b.optString("chargeMode")),
                        rate = b.optDouble("rate", 0.0)
                    )
                }
                val comps = mutableListOf<RateComponent>()
                val cArr = o.optJSONArray("components") ?: JSONArray()
                for (j in 0 until cArr.length()) {
                    val c = cArr.getJSONObject(j)
                    comps += RateComponent(
                        id = c.getString("id"),
                        code = c.optString("code", ""),
                        label = c.optString("label", ""),
                        calcMethod = ComponentCalcMethod.fromString(c.optString("calcMethod")),
                        rateValue = c.optDouble("rateValue", 0.0),
                        isVatable = c.optBoolean("isVatable", true),
                        conditionFlag = if (c.has("conditionFlag") && !c.isNull("conditionFlag")) c.getString("conditionFlag") else null
                    )
                }
                schedules += RateSchedule(
                    id = o.getString("id"),
                    providerSlug = o.getString("providerSlug"),
                    providerName = o.getString("providerName"),
                    utilityType = UtilityType.fromString(o.optString("utilityType")),
                    effectiveLabel = o.optString("effectiveLabel", "Reference"),
                    vatPercent = o.optDouble("vatPercent", 12.0),
                    headlineRate = if (o.has("headlineRate") && !o.isNull("headlineRate")) o.getDouble("headlineRate") else null,
                    isOverride = o.optBoolean("isOverride", false),
                    brackets = brackets,
                    components = comps
                )
            }
        }

        return MeteryState(
            meters = meters,
            readings = readings,
            appliances = appliances,
            rateSchedules = if (schedules.isNotEmpty()) schedules else Seeds.defaultRateSchedules()
        )
    }
}
