package com.messenger.client.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MessageMappingTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void loginFactoryProducesCorrectFrame() throws Exception {
        Message msg = Message.login("alice", "secret");

        String json = mapper.writeValueAsString(msg);

        assertThat(msg.getType()).isEqualTo(MessageType.LOGIN);
        assertThat(json).contains("\"type\":\"LOGIN\"")
                .contains("\"username\":\"alice\"")
                .contains("\"password\":\"secret\"");
    }

    @Test
    void sendFactoryOmitsAuthFields() throws Exception {
        Message msg = Message.send("bob", "hi");

        String json = mapper.writeValueAsString(msg);

        assertThat(msg.getType()).isEqualTo(MessageType.MESSAGE);
        assertThat(json).contains("\"to\":\"bob\"")
                .contains("\"text\":\"hi\"")
                .doesNotContain("\"username\"")
                .doesNotContain("\"password\"")
                .doesNotContain("\"from\"")
                .doesNotContain("\"timestamp\"");
    }

    @Test
    void deserialization_acceptsLoginResultWithRoster() throws Exception {
        String json = """
                {"type":"LOGIN_RESULT","success":true,"username":"alice",
                 "users":[{"username":"alice","online":true},{"username":"bob","online":false}]}""";

        Message parsed = mapper.readValue(json, Message.class);

        assertThat(parsed.getType()).isEqualTo(MessageType.LOGIN_RESULT);
        assertThat(parsed.getSuccess()).isTrue();
        assertThat(parsed.getUsers()).extracting(UserInfo::getUsername).containsExactly("alice", "bob");
        assertThat(parsed.getUsers()).extracting(UserInfo::isOnline).containsExactly(true, false);
    }

    @Test
    void deserialization_ignoresUnknownFields() throws Exception {
        String json = """
                {"type":"USER_STATUS","username":"bob","online":true,"newField":"ignored"}""";

        Message parsed = mapper.readValue(json, Message.class);

        assertThat(parsed.getType()).isEqualTo(MessageType.USER_STATUS);
        assertThat(parsed.getUsername()).isEqualTo("bob");
        assertThat(parsed.getOnline()).isTrue();
    }
}
