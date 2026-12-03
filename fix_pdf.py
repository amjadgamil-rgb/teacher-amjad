import re

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

old_func = """    private fun saveAndOpenPdf(context: Context, pdfDocument: PdfDocument, filename: String) {
        val file = File(context.cacheDir, filename)
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(Intent.createChooser(viewIntent, "فتح ملف PDF"))
    }"""

new_func = """    fun saveAndOpenPdf(context: Context, pdfDocument: PdfDocument, filename: String, action: String = Intent.ACTION_VIEW) {
        val file = File(context.cacheDir, filename)
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(action).apply {
            if (action == Intent.ACTION_VIEW) {
                setDataAndType(uri, "application/pdf")
            } else {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        val title = if (action == Intent.ACTION_VIEW) "فتح ملف PDF" else "مشاركة ملف PDF"
        context.startActivity(Intent.createChooser(intent, title))
    }"""

content = content.replace(old_func, new_func)
content = content.replace("saveAndOpenPdf(context, pdfDocument, fileName)", "saveAndOpenPdf(context, pdfDocument, fileName, Intent.ACTION_VIEW)")
content = content.replace("saveAndSharePdf(context, pdfDocument, fileName, Intent.ACTION_SEND)", "saveAndOpenPdf(context, pdfDocument, fileName, Intent.ACTION_SEND)")

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)

