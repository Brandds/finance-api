package com.brandon.finance;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.brandon.finance.auth.service.JwtService;
import com.brandon.finance.category.entity.Category;
import com.brandon.finance.category.enums.CategoryIconEnum;
import com.brandon.finance.category.repository.CategoryRepository;
import com.brandon.finance.user.entity.User;
import com.brandon.finance.user.enums.Role;
import com.brandon.finance.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExpenseCategoryIntegrationTest {
    private static final String CATEGORIES = "/api/v1/categories";
    private static final String EXPENSES = "/api/v1/expenses";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired CategoryRepository categories;

    @Test
    void ownerCanReadCategoryAndExpenseWhileAnotherUserCannotReadOrDeleteThem() throws Exception {
        User ownerUser = createUser();
        String owner = bearerToken(ownerUser);
        String other = bearerToken(createUser());

        var ownedCategory = new Category();
        ownedCategory.setName("Mercado");
        ownedCategory.setIcon(CategoryIconEnum.FOOD);
        ownedCategory.setUser(ownerUser);
        long category = categories.saveAndFlush(ownedCategory).getId();
        long expense = create(EXPENSES, owner, """
            {"description":"Compras","amount":24.50,"date":"2026-06-01","categoryId":%d}
            """.formatted(category));

        mvc.perform(get(CATEGORIES + "/{id}", category).header(HttpHeaders.AUTHORIZATION, other))
            .andExpect(status().isNotFound());
        mvc.perform(get(EXPENSES + "/{id}", expense).header(HttpHeaders.AUTHORIZATION, other))
            .andExpect(status().isNotFound());
        mvc.perform(delete(EXPENSES + "/{id}", expense).header(HttpHeaders.AUTHORIZATION, other))
            .andExpect(status().isNotFound());

        mvc.perform(get(CATEGORIES + "/{id}", category).header(HttpHeaders.AUTHORIZATION, owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Mercado"));
        mvc.perform(get(EXPENSES + "/{id}", expense).header(HttpHeaders.AUTHORIZATION, owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.description").value("Compras"))
            .andExpect(jsonPath("$.data.categoryId").value(category));
    }

    private long create(String path, String token, String body) throws Exception {
        var response = mvc.perform(post(path)
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").isNumber())
            .andReturn().getResponse();
        return json.readTree(response.getContentAsString()).path("data").path("id").asLong();
    }

    private User createUser() {
        String email = "integration-" + UUID.randomUUID() + "@example.test";
        String cpf = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000_000L, 100_000_000_000L));
        var user = new User("Integration User", email, "test-placeholder", Role.USER, cpf);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwt.generateToken(user);
    }
}
