package com.aha.wealth.domain.csvimport

/** `aha-mau-tai-san.csv`: the twelve columns in order and three example rows (spec F-016). */
object TemplateRows {
    const val FILE_NAME = "aha-mau-tai-san.csv"

    val rows: List<List<String>> =
        listOf(
            ImportColumn.entries.map { it.title },
            listOf(
                "Sổ tiết kiệm 12 tháng",
                "Tiền gửi",
                "Vietcombank",
                "Ngân hàng",
                "Tổng giá trị",
                "",
                "",
                "",
                "200.000.000",
                "",
                "Đáo hạn 06/2027",
                "",
            ),
            listOf(
                "FPT",
                "Cổ phiếu",
                "TCBS",
                "Công ty chứng khoán",
                "Số lượng × giá",
                "cổ phiếu",
                "1.000",
                "85.000",
                "",
                "80.000.000",
                "",
                "",
            ),
            listOf(
                "Vàng nhẫn",
                "Vàng",
                "Két nhà",
                "Tiền mặt/Két",
                "Số lượng × giá",
                "chỉ",
                "2",
                "7.500.000",
                "",
                "",
                "",
                "",
            ),
        )
}
