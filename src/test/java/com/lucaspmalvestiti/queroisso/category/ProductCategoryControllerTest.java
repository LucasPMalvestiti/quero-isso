package com.lucaspmalvestiti.queroisso.category;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ProductCategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "CONSUMER")
    void shouldReturnAllCategoriesInOrder() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))

                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("ELECTRONICS"))
                .andExpect(jsonPath("$[0].name").value("Electronics"))

                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].code").value("COMPUTERS_ACCESSORIES"))
                .andExpect(jsonPath("$[1].name").value("Computers & Accessories"))

                .andExpect(jsonPath("$[2].id").value(3))
                .andExpect(jsonPath("$[2].code").value("HOME_DECOR"))
                .andExpect(jsonPath("$[2].name").value("Home & Decor"))

                .andExpect(jsonPath("$[3].id").value(4))
                .andExpect(jsonPath("$[3].code").value("APPLIANCES"))
                .andExpect(jsonPath("$[3].name").value("Appliances"))

                .andExpect(jsonPath("$[4].id").value(5))
                .andExpect(jsonPath("$[4].code").value("SPORTS_OUTDOORS"))
                .andExpect(jsonPath("$[4].name").value("Sports & Outdoors"))

                .andExpect(jsonPath("$[5].id").value(6))
                .andExpect(jsonPath("$[5].code").value("FASHION_ACCESSORIES"))
                .andExpect(jsonPath("$[5].name").value("Fashion & Accessories"))

                .andExpect(jsonPath("$[6].id").value(7))
                .andExpect(jsonPath("$[6].code").value("AUTOMOTIVE"))
                .andExpect(jsonPath("$[6].name").value("Automotive"))

                .andExpect(jsonPath("$[7].id").value(8))
                .andExpect(jsonPath("$[7].code").value("OTHER"))
                .andExpect(jsonPath("$[7].name").value("Other"));
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());
    }
}