package Application;


import jakarta.servlet.http.HttpSession;
import org.example.ActualUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.RequestParam;


@Controller
public class CatalogController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/catalog")
    public String showCatalog(HttpSession session, Model model) {

        ActualUser user = (ActualUser) session.getAttribute("user");

        // Перевіряємо чи зареєстрований
        boolean isRegistratedUser = user != null && user.isRegistratedUser();

        // Передаємо в шаблон
        model.addAttribute("isRegistratedUser", isRegistratedUser);

        return "catalog"; // = catalog.html з templates/
    }


    @PostMapping("/catalog/search")
    public String searchProducts(@RequestParam(name = "materialBase", required = false) List<String> materialBaseList, Model model) {
        String sql = "CALL FilterProductsByAttributes(?, ?, ?, ?, ?, ?)";

        List<Map<String, Object>> products = new ArrayList<>();

        if (materialBaseList != null) {
            System.out.println(materialBaseList);
            for (String materialBase : materialBaseList) {
                System.out.println("11");
                if ("Цементна".equals(materialBase)) {
                    System.out.println("22");
                    List<Map<String, Object>> partialProducts = jdbcTemplate.queryForList(sql,
                            500,
                            1000,
                            "Цементна",
                            10,
                            "B10",
                            "Ceresit"
                    );
                    products.addAll(partialProducts);
                } else if ("Мінеральна".equals(materialBase)) {
                    List<Map<String, Object>> partialProducts = jdbcTemplate.queryForList(sql,
                            1000,
                            1500,
                            "Мінеральна",
                            10,
                            "B20",
                            "Knauf"
                    );
                    products.addAll(partialProducts);
                }
                // Можна додати ще варіанти для "Полімерна", "Металева", якщо потрібні!
            }
        }

        model.addAttribute("products", products);
        return "catalog";
    }

    @PostMapping("/catalog/recommend")
    public String recommendProducts(
            @RequestParam(name = "workType", required = false) List<String> workTypeList,
            Model model) {

        String sql = "CALL GetMatchingProducts_v2(?, ?, ?)";

        List<Map<String, Object>> products = new ArrayList<>();
        String breadcrumbType = ""; // буде або "internal", або "external"

        if (workTypeList != null) {
            System.out.println(workTypeList);
            for (String workType : workTypeList) {
                if ("Внутрішні роботи".equals(workType)) {
                    System.out.println("Вибрано: Внутрішні роботи");

                    List<Map<String, Object>> partialProducts = jdbcTemplate.queryForList(sql,
                            1, // Внутрішні роботи
                            1, // Кухня
                            2  // Сантехнічні роботи
                    );
                    products.addAll(partialProducts);

                    breadcrumbType = "internal"; // Показуємо хлібні крихти для внутрішніх робіт
                } else if ("Зовнішні роботи".equals(workType)) {
                    System.out.println("Вибрано: Зовнішні роботи");

                    List<Map<String, Object>> partialProducts = jdbcTemplate.queryForList(sql,
                            2, // Зовнішні роботи
                            5, // Траси інженерних комунікацій
                            1  // Електромонтажні роботи
                    );
                    products.addAll(partialProducts);

                    breadcrumbType = "external"; // Показуємо хлібні крихти для зовнішніх робіт
                }
            }
        }

        model.addAttribute("products", products);
        model.addAttribute("isRegistratedUser", true);
        model.addAttribute("breadcrumbType", breadcrumbType); // <-- передаємо тип
        return "catalog"; // Повертаємо сторінку каталогу
    }

}



