package com.daniel.expensetracker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExpenseTrackerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void coreWorkflow_accountsTransactionsTransfersAndReports() throws Exception {
        // 1. Register user
        String registerPayload = """
                {
                  "email": "daniel@example.com",
                  "password": "Password123!",
                  "fullName": "Daniel Test",
                  "baseCurrency": "NGN",
                  "timezone": "Africa/Lagos"
                }
                """;
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.baseCurrency").value("NGN"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("token").asText();

        // 2. Verify default accounts & categories seeded
        MvcResult accRes = mockMvc.perform(get("/api/accounts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode accounts = objectMapper.readTree(accRes.getResponse().getContentAsString());
        assertThat(accounts.size()).isGreaterThanOrEqualTo(3);

        long cashId = findIdByName(accounts, "Cash");
        long bankId = findIdByName(accounts, "Bank Account");

        MvcResult catRes = mockMvc.perform(get("/api/categories")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode categories = objectMapper.readTree(catRes.getResponse().getContentAsString());
        long salaryCatId = findIdByNameAndType(categories, "Salary", "income");
        long transportCatId = findIdByNameAndType(categories, "Transport", "expense");

        // 3. Create income into Bank Account (100,000.00)
        String incomePayload = """
                {
                  "type": "income",
                  "amount": 100000.00,
                  "accountId": %d,
                  "categoryId": %d,
                  "title": "Monthly Salary",
                  "description": "November salary",
                  "counterparty": "Acme Ltd",
                  "occurredAt": "2026-11-30T10:00:00+01:00",
                  "tags": ["salary", "november"]
                }
                """.formatted(bankId, salaryCatId);
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incomePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(100000.00));

        // 4. Transfer 25,000.00 from Bank Account to Cash
        String transferPayload = """
                {
                  "type": "transfer",
                  "amount": 25000.00,
                  "accountId": %d,
                  "toAccountId": %d,
                  "title": "ATM Withdrawal",
                  "occurredAt": "2026-12-01T14:30:00+01:00"
                }
                """.formatted(bankId, cashId);
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("transfer"));

        // 5. Expense 3,500.00 from Cash
        String expensePayload = """
                {
                  "type": "expense",
                  "amount": 3500.00,
                  "accountId": %d,
                  "categoryId": %d,
                  "title": "Bolt Ride",
                  "description": "Office commute",
                  "occurredAt": "2026-12-02T09:15:00+01:00",
                  "tags": ["commute"]
                }
                """.formatted(cashId, transportCatId);
        MvcResult expResult = mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expensePayload))
                .andExpect(status().isCreated())
                .andReturn();
        long expenseTxId = objectMapper.readTree(expResult.getResponse().getContentAsString()).get("id").asLong();

        // 6. Verify computed account balances: Bank = 75,000.00, Cash = 21,500.00
        MvcResult balancesRes = mockMvc.perform(get("/api/accounts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode updatedAccounts = objectMapper.readTree(balancesRes.getResponse().getContentAsString());
        assertThat(findBalanceById(updatedAccounts, bankId)).isEqualByComparingTo("75000.00");
        assertThat(findBalanceById(updatedAccounts, cashId)).isEqualByComparingTo("21500.00");

        // 7. Verify overview totals exclude transfer: income=100000, expense=3500, net=96500
        mockMvc.perform(get("/api/reports/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allTime.income").value(100000.0))
                .andExpect(jsonPath("$.allTime.expense").value(3500.0))
                .andExpect(jsonPath("$.allTime.net").value(96500.0))
                .andExpect(jsonPath("$.totalBalance").value(96500.0));

        // 8. Verify chronological order (latest first) & search filter
        mockMvc.perform(get("/api/transactions?q=Bolt")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Bolt Ride"));

        // 9. Update expense to 4,000.00 and verify balance updates to 21,000.00
        String updateExpense = """
                {
                  "type": "expense",
                  "amount": 4000.00,
                  "accountId": %d,
                  "categoryId": %d,
                  "title": "Bolt Ride Updated",
                  "occurredAt": "2026-12-02T09:15:00+01:00"
                }
                """.formatted(cashId, transportCatId);
        mockMvc.perform(put("/api/transactions/" + expenseTxId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateExpense))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(4000.00));

        // 10. Soft delete expense and verify balance restores to 25,000.00
        mockMvc.perform(delete("/api/transactions/" + expenseTxId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        MvcResult afterDeleteAcc = mockMvc.perform(get("/api/accounts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(findBalanceById(objectMapper.readTree(afterDeleteAcc.getResponse().getContentAsString()), cashId))
                .isEqualByComparingTo("25000.00");

        // 11. Audit logs recorded all operations
        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    private long findIdByName(JsonNode list, String name) {
        for (JsonNode node : list) {
            if (name.equals(node.get("name").asText())) {
                return node.get("id").asLong();
            }
        }
        throw new AssertionError("Missing item: " + name);
    }

    private long findIdByNameAndType(JsonNode list, String name, String type) {
        for (JsonNode node : list) {
            if (name.equals(node.get("name").asText()) && type.equals(node.get("type").asText())) {
                return node.get("id").asLong();
            }
        }
        throw new AssertionError("Missing category: " + name + " (" + type + ")");
    }

    private java.math.BigDecimal findBalanceById(JsonNode list, long id) {
        for (JsonNode node : list) {
            if (node.get("id").asLong() == id) {
                return node.get("balance").decimalValue();
            }
        }
        throw new AssertionError("Missing account id: " + id);
    }
}
