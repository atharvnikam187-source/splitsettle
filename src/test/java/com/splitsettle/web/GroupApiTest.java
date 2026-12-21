package com.splitsettle.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class GroupApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void fullFlowFromExpensesToSettledUp() throws Exception {
        JsonNode group = postJson("/api/groups",
                "{\"name\":\"Goa trip\",\"members\":[\"Asha\",\"Ravi\",\"Neha\"]}", 201);
        long groupId = group.get("id").asLong();
        long asha = group.get("members").get(0).get("id").asLong();
        long ravi = group.get("members").get(1).get("id").asLong();
        long neha = group.get("members").get(2).get("id").asLong();

        // Asha pays Rs 3000 for everyone; Ravi pays Rs 900 for Ravi and Neha.
        postJson("/api/groups/" + groupId + "/expenses", """
                {"description":"Hotel","amount":"3000","paidBy":%d,"participants":[%d,%d,%d]}
                """.formatted(asha, asha, ravi, neha), 201);
        postJson("/api/groups/" + groupId + "/expenses", """
                {"description":"Dinner","amount":"900","paidBy":%d,"participants":[%d,%d]}
                """.formatted(ravi, ravi, neha), 201);

        mvc.perform(get("/api/groups/" + groupId + "/balances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].netPaise").value(200_000))
                .andExpect(jsonPath("$[1].netPaise").value(-55_000))
                .andExpect(jsonPath("$[2].netPaise").value(-145_000));

        JsonNode plan = getJson("/api/groups/" + groupId + "/settlements");
        // Without simplification: Ravi->Asha, Neha->Asha, Neha->Ravi (3). Simplified: 2.
        org.assertj.core.api.Assertions.assertThat(plan.get("unsimplifiedTransferCount").asInt()).isEqualTo(3);
        org.assertj.core.api.Assertions.assertThat(plan.get("transferCount").asInt()).isEqualTo(2);

        // Pay every suggested transfer, then nobody owes anything.
        for (JsonNode t : plan.get("transfers")) {
            String amount = String.valueOf(t.get("amountPaise").asLong() / 100.0);
            postJson("/api/groups/" + groupId + "/payments", """
                    {"from":%d,"to":%d,"amount":"%s"}
                    """.formatted(t.get("from").get("id").asLong(), t.get("to").get("id").asLong(), amount), 201);
        }
        mvc.perform(get("/api/groups/" + groupId + "/settlements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transferCount").value(0));
    }

    @Test
    void rejectsBadInputWithAClearMessage() throws Exception {
        mvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Flat\",\"members\":[\"Sam\",\"sam\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Member names must be unique: sam"));

        JsonNode group = postJson("/api/groups", "{\"name\":\"Flat\",\"members\":[\"Sam\",\"Ali\"]}", 201);
        long id = group.get("id").asLong();
        long sam = group.get("members").get(0).get("id").asLong();

        mvc.perform(post("/api/groups/" + id + "/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Rent\",\"amount\":\"10.999\",\"paidBy\":" + sam
                                + ",\"participants\":[" + sam + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Amount can have at most 2 decimal places"));

        mvc.perform(get("/api/groups/999999")).andExpect(status().isNotFound());
    }

    private JsonNode postJson(String url, String body, int expectedStatus) throws Exception {
        String response = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response);
    }

    private JsonNode getJson(String url) throws Exception {
        return json.readTree(mvc.perform(get(url)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
