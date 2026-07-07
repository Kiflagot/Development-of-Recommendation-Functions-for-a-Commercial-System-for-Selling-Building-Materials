package Application;

import org.springframework.stereotype.Controller;
import org.example.ActualUser;
import java.sql.Connection;
import java.sql.CallableStatement;
import java.sql.ResultSet;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;


@Controller
public class MainPageController {

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @GetMapping("/")
    public String showIndex(HttpSession session, Model model) {
        ActualUser user = (ActualUser) session.getAttribute("user");
        boolean isRegistratedUser = user != null && user.isRegistratedUser();
        boolean isAdmin = user != null && user.isAdmin();
        model.addAttribute("isRegistratedUser", isRegistratedUser);
        model.addAttribute("isAdmin", isAdmin); // <-- Додаємо статус адміністратора
        return "index";
    }

    @PostMapping("/login")
    public String login(@RequestParam("username") String username,
                        @RequestParam("password") String password,
                        HttpSession session,
                        Model model) {
        if ("111".equals(username) && "111".equals(password)) {
            ActualUser user = new ActualUser();
            user.setRegistratedUser(true);
            user.setAdmin(false); // НЕ адміністратор
            session.setAttribute("user", user);
        } else if ("222".equals(username) && "222".equals(password)) {
            ActualUser user = new ActualUser();
            user.setRegistratedUser(true);
            user.setAdmin(true); // ЦЕ адміністратор
            session.setAttribute("user", user);
        } else {
            model.addAttribute("error", "Невірний логін або пароль");
        }
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate(); // Очищаємо всю сесію
        return "redirect:/"; // Повертаємо на головну сторінку
    }

    @GetMapping("/test-forecast")
    public String testForecast() {
        try (Connection conn = jdbcTemplate.getDataSource().getConnection();
             CallableStatement stmt = conn.prepareCall("{CALL ForecastProductDemandByMonth(1, 6, 6)}")) {

            boolean hasResults = stmt.execute();

            // Перший результат — прогноз
            if (hasResults) {
                try (ResultSet rs = stmt.getResultSet()) {
                    if (rs.next()) {
                        int forecast = rs.getInt("PredictedSales");
                        System.out.println("Forecast: " + forecast);
                    }
                }
            }

            // Перехід до наступного ResultSet
            if (stmt.getMoreResults()) {
                try (ResultSet rs2 = stmt.getResultSet()) {
                    System.out.println("Sales Data:");
                    while (rs2.next()) {
                        int rowNum = rs2.getInt("row_num");
                        int yearNum = rs2.getInt("year_num");
                        int salesCount = rs2.getInt("sales_count");
                        System.out.println("Row: " + rowNum + ", Year: " + yearNum + ", Sales: " + salesCount);
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/";
    }

}

