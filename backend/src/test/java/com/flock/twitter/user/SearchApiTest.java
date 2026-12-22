package com.flock.twitter.user;

import com.flock.twitter.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;

class SearchApiTest extends ApiTest {

    private User ada;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada", "Ada Lovelace");
        accounts.create("grace_h", "Grace Hopper");
        accounts.create("nevada", "Élodie 100%");
    }

    @ParameterizedTest
    @CsvSource({
            "LOVE, ada", // name, any case
            "hopper, grace_h",
            "@grace, grace_h",
            "élo, nevada",
            "%, nevada", // wildcards are ordinary characters
            "_, grace_h",
            "' hopper ', grace_h",
    })
    void findsPeopleByNameOrUsername(String query, String username) throws Exception {
        assertThat(search(query)).containsExactly(username);
    }

    @Test
    void putsUsernamesThatStartWithTheTextFirst() throws Exception {
        accounts.create("aaa", "Trinidad"); // would sort first alphabetically

        assertThat(search("ad")).containsExactly("ada", "aaa", "nevada");
    }

    @Test
    void findsNobodyWhenNothingMatches() throws Exception {
        assertThat(search("zzz")).isEmpty();
        assertThat(search("\\")).isEmpty();
    }

    @Test
    void listsUpToTwentyPeopleWhenBlank() throws Exception {
        assertThat(search("")).containsExactly("ada", "grace_h", "nevada");

        IntStream.range(0, 30).forEach(i -> accounts.create("user_" + i));
        assertThat(search(" ")).hasSize(20);
    }

    @Test
    void saysWhomTheViewerFollowsAndHidesEmails() {
        sendAs(ada, PUT, "/api/users/grace_h/follow", "");

        assertThat(getAs(ada, "/api/users?query=grace")).bodyJson().isStrictlyEqualTo("""
                [{"username": "grace_h", "displayName": "Grace Hopper", "bio": "", "followedByMe": true}]""");
    }

    @Test
    void needsALogin() {
        assertThat(send(GET, "/api/users?query=ada", "")).hasStatus(401);
    }

    private List<String> search(String query) throws Exception {
        String json = getAs(ada, "/api/users?query={query}", query)
                .getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(json, "$[*].username");
    }
}
