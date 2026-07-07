package Application;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.example.ActualUser;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Controller
public class AdminController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/admin/stock")
    public String showStockRecommendation(Model model) {
        // 1. Витягуємо продукти
        String sql = "SELECT p.id, p.name, p.quantity, u.name AS unitName " +
                "FROM product p " +
                "JOIN UnitsList u ON p.fk_UnitsList = u.id";

        List<Map<String, Object>> products = jdbcTemplate.queryForList(sql);

        // 2. Додаємо прогноз кожному продукту
        for (Map<String, Object> product : products) {
            Integer productId = (Integer) product.get("id");
            Integer forecast = getForecast(productId, 6, 6); // 6 — місяць червень, 6 — кількість років для прогнозу
            product.put("forecast", forecast);
        }

        model.addAttribute("products", products);

        model.addAttribute("isAdmin", true);
        return "Stok_recomendation";
    }

    // Допоміжний метод для виклику процедури
    private Integer getForecast(Integer productId, int month, int periods) {
        return jdbcTemplate.execute((Connection connection) -> {
            try (CallableStatement callableStatement = connection.prepareCall("{CALL ForecastProductDemandByMonth(?, ?, ?)}")) {
                callableStatement.setInt(1, productId);
                callableStatement.setInt(2, month);
                callableStatement.setInt(3, periods);

                boolean hasResults = callableStatement.execute();
                if (hasResults) {
                    try (ResultSet rs = callableStatement.getResultSet()) {
                        if (rs.next()) {
                            return rs.getInt("PredictedSales");
                        }
                    }
                }
            }
            return null; // якщо немає даних
        });
    }


    @GetMapping("/admin/stock/details/{id}")
    public String showProductDetails(@PathVariable("id") Long productId,
                                     @RequestParam( value = "periodsCount", defaultValue = "6") int periodsCount,
                                     Model model) {
        // Основна інформація про продукт
        String productSql = "SELECT p.id, p.name, p.description, p.price, p.quantity, u.name AS unitName " +
                "FROM product p " +
                "JOIN UnitsList u ON p.fk_UnitsList = u.id " +
                "WHERE p.id = ?";
        Map<String, Object> product = jdbcTemplate.queryForMap(productSql, productId);

        // Характеристики
        String attributesSql = "SELECT par.ParametersName, " +
                "       COALESCE(ti.INTvalue, tt.CHARvalue) AS value " +
                "FROM parameters par " +
                "LEFT JOIN type_int ti ON par.id = ti.fk_parameters AND ti.fk_product = ? " +
                "LEFT JOIN type_text tt ON par.id = tt.fk_parameters AND tt.fk_product = ? " +
                "WHERE (ti.fk_product = ? OR tt.fk_product = ?)";
        List<Map<String, Object>> attributes = jdbcTemplate.queryForList(attributesSql, productId, productId, productId, productId);

        // Історичні дані продажів
        List<Integer> years = new ArrayList<>();
        List<Integer> sales = new ArrayList<>();

        String historicalSalesSql = "SELECT YEAR(o.date) AS year, SUM(b.quantity) AS total_quantity " +
                "FROM `Order` o " +
                "JOIN Basket b ON o.id = b.fk_order " +
                "WHERE b.fk_product = ? AND MONTH(o.date) = 6 " +
                "GROUP BY YEAR(o.date) " +
                "ORDER BY year ASC";




        List<Map<String, Object>> salesData = jdbcTemplate.queryForList(historicalSalesSql, productId);
        if (salesData.size() > periodsCount) {
            salesData = salesData.subList(salesData.size() - periodsCount, salesData.size());
        }
        for (Map<String, Object> row : salesData) {
            years.add(((Number) row.get("year")).intValue());
            sales.add(((Number) row.get("total_quantity")).intValue());
        }

        // Викликаємо процедуру і дістаємо forecast + intercept
        Map<String, Object> forecastResult = jdbcTemplate.execute((Connection connection) -> {
            try (CallableStatement callableStatement = connection.prepareCall("{CALL ForecastProductDemandByMonth(?, 6, ?)}")) {
                callableStatement.setLong(1, productId);
                callableStatement.setInt(2, periodsCount);

                boolean hasResults = callableStatement.execute();
                if (hasResults) {
                    try (ResultSet rs = callableStatement.getResultSet()) {
                        if (rs.next()) {
                            Map<String, Object> result = new HashMap<>();
                            result.put("forecast", rs.getInt("PredictedSales"));
                            result.put("intercept", rs.getDouble("Intercept"));
                            return result;
                        }
                    }
                }
                return null;
            }
        });

        Integer forecast = null;
        Double intercept = null;
        if (forecastResult != null) {
            forecast = (Integer) forecastResult.get("forecast");
            intercept = (Double) forecastResult.get("intercept");
        }

        model.addAttribute("product", product);
        model.addAttribute("attributes", attributes);
        model.addAttribute("years", years);
        model.addAttribute("sales", sales);
        model.addAttribute("forecast", forecast);
        model.addAttribute("intercept", intercept);
        model.addAttribute("periodsCount", periodsCount); // <-- додати ось це!
        model.addAttribute("isAdmin", true);

        return "Stok_recomendation_detail";
    }
}
