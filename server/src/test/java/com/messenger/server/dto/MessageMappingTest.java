package com.messenger.server.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MessageMappingTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void chatMessage_serializesEveryFieldExceptNulls() throws Exception {
        Message msg = Message.chat("alice", "bob", "hi", 1700000000000L);

        String json = mapper.writeValueAsString(msg);

        assertThat(json).contains("\"type\":\"MESSAGE\"")
                .contains("\"from\":\"alice\"")
                .contains("\"to\":\"bob\"")
                .contains("\"text\":\"hi\"")
                .contains("\"timestamp\":1700000000000")
                .doesNotContain("\"username\"")
                .doesNotContain("\"password\"");
    }

    @Test
    void loginResult_includesUsersAndSuccessFlag() throws Exception {
        Message msg = Message.loginResult(true, "alice", null,
                List.of(new UserInfo("alice", true), new UserInfo("bob", false)));

        String json = mapper.writeValueAsString(msg);

        assertThat(json).contains("\"type\":\"LOGIN_RESULT\"")
                .contains("\"success\":true")
                .contains("\"alice\"")
                .contains("\"bob\"")
                .doesNotContain("\"text\"");
    }

    @Test
    void deserialization_ignoresUnknownFields_forForwardCompatibility() throws Exception {
        String json = """
                {"type":"MESSAGE","from":"alice","to":"bob","text":"hi",
                 "timestamp":1700000000000,"newFieldFromFutureClient":42}""";

        Message parsed = mapper.readValue(json, Message.class);

        assertThat(parsed.getType()).isEqualTo(MessageType.MESSAGE);
        assertThat(parsed.getFrom()).isEqualTo("alice");
        assertThat(parsed.getText()).isEqualTo("hi");
    }

    @Test
    void roundTrip_preservesEquality_forUserStatus() throws Exception {
        Message original = Message.userStatus("alice", true);
        Message restored = mapper.readValue(mapper.writeValueAsString(original), Message.class);

        assertThat(restored.getType()).isEqualTo(original.getType());
        assertThat(restored.getUsername()).isEqualTo(original.getUsername());
        assertThat(restored.getOnline()).isEqualTo(original.getOnline());
    }
}
