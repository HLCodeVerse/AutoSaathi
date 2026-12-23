package com.example.domain

object TemplateFormatter {

    fun defaultTemplate(type: TemplateType, language: AppLanguage): String = when (language) {
        AppLanguage.ODIA -> when (type) {
            TemplateType.REMINDER ->
                "ନମସ୍କାର {parent}, {student} ଙ୍କ {month} ମାସର ସ୍କୁଲ ଅଟୋ ଫି {due} ବାକି ଅଛି। ଦୟାକରି ଶୀଘ୍ର ପଠାନ୍ତୁ। UPI: {upi}। ଧନ୍ୟବାଦ।"
            TemplateType.RECEIPT ->
                "ନମସ୍କାର {parent}, {student} ଙ୍କ {month} ମାସର ଫି {due} ମିଳିଲା। ଧନ୍ୟବାଦ! - AutoSaathi"
            TemplateType.ABSENCE ->
                "ନମସ୍କାର {parent}, {student} ଆଜି ସ୍କୁଲ ଅଟୋରେ ଆସିନାହାନ୍ତି। କିଛି ଅସୁବିଧା ଅଛି କି? - AutoSaathi"
            TemplateType.HOLIDAY ->
                "ନମସ୍କାର {parent}, ଆସନ୍ତା କାଲି ସ୍କୁଲ ଛୁଟି ଥିବାରୁ ଅଟୋ ଚାଲିବ ନାହିଁ। - AutoSaathi"
        }
        AppLanguage.HINDI -> when (type) {
            TemplateType.REMINDER ->
                "नमस्ते {parent}, {student} की {month} महीने की स्कूल ऑटो फीस {due} बाकी है। कृपया जल्द जमा करें। UPI: {upi}। धन्यवाद।"
            TemplateType.RECEIPT ->
                "नमस्ते {parent}, {student} की {month} महीने की फीस {due} प्राप्त हुई। धन्यवाद! - AutoSaathi"
            TemplateType.ABSENCE ->
                "नमस्ते {parent}, {student} आज स्कूल ऑटो में अनुपस्थित रहे। सब ठीक है न? - AutoSaathi"
            TemplateType.HOLIDAY ->
                "नमस्ते {parent}, कल स्कूल की छुट्टी के कारण ऑटो बंद रहेगा। - AutoSaathi"
        }
        AppLanguage.ENGLISH -> when (type) {
            TemplateType.REMINDER ->
                "Hello {parent}, {student}'s school auto fee of {due} for {month} is pending. Please pay via UPI: {upi}. Thank you."
            TemplateType.RECEIPT ->
                "Hello {parent}, received {due} for {student}'s {month} school auto fee. Thank you! - AutoSaathi"
            TemplateType.ABSENCE ->
                "Hello {parent}, {student} was absent on the school auto today. Hope everything is fine. - AutoSaathi"
            TemplateType.HOLIDAY ->
                "Hello {parent}, there is a school holiday so the auto will not operate. - AutoSaathi"
        }
    }

    fun format(
        template: String,
        parent: String,
        student: String,
        month: String,
        due: String,
        upi: String
    ): String {
        return template
            .replace("{parent}", parent.ifBlank { "Parent" })
            .replace("{student}", student)
            .replace("{month}", month)
            .replace("{due}", due)
            .replace("{upi}", upi.ifBlank { "-" })
    }
}
