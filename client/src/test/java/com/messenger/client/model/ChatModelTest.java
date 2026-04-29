package com.messenger.client.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatModelTest {

    private ChatModel model;

    @BeforeEach
    void setUp() {
        model = new ChatModel("alice");
    }

    @Test
    void setContacts_excludesSelf() {
        model.setContacts(List.of(
                new Contact("alice", true),
                new Contact("bob", false),
                new Contact("carol", true)
        ));

        assertThat(model.getContacts()).extracting(Contact::getUsername)
                .containsExactly("bob", "carol");
    }

    @Test
    void setContacts_preservesInsertionOrder() {
        model.setContacts(List.of(
                new Contact("zara", false),
                new Contact("bob", false),
                new Contact("alice", false)
        ));

        assertThat(model.getContacts()).extracting(Contact::getUsername)
                .containsExactly("zara", "bob");
    }

    @Test
    void setOnline_updatesExistingContact() {
        model.setContacts(List.of(new Contact("bob", false)));

        model.setOnline("bob", true);

        assertThat(model.getContact("bob").isOnline()).isTrue();
    }

    @Test
    void setOnline_createsContact_whenUnknownUserComesOnline() {
        model.setOnline("dave", true);

        Contact dave = model.getContact("dave");
        assertThat(dave).isNotNull();
        assertThat(dave.isOnline()).isTrue();
    }

    @Test
    void setOnline_ignoresSelf() {
        model.setOnline("alice", true);

        assertThat(model.getContact("alice")).isNull();
    }

    @Test
    void appendMessage_recordsHistoryPerPeer() {
        ChatMessage hi = new ChatMessage("alice", "hi", 1L);
        ChatMessage yo = new ChatMessage("bob", "yo", 2L);

        model.appendMessage("bob", hi);
        model.appendMessage("bob", yo);
        model.appendMessage("carol", new ChatMessage("alice", "hey", 3L));

        assertThat(model.getHistory("bob")).containsExactly(hi, yo);
        assertThat(model.getHistory("carol")).hasSize(1);
        assertThat(model.getHistory("dave")).isEmpty();
    }

    @Test
    void getHistory_returnsUnmodifiableList() {
        model.appendMessage("bob", new ChatMessage("bob", "hi", 1L));
        List<ChatMessage> history = model.getHistory("bob");

        assertThatThrownBy(() -> history.add(new ChatMessage("alice", "x", 2L)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getSelfUsername_returnsConstructorValue() {
        assertThat(model.getSelfUsername()).isEqualTo("alice");
    }
}
