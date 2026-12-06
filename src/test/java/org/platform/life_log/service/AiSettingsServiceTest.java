package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
class AiSettingsServiceTest extends AbstractIntegrationTest {

    private static final ModelSelection OLD_ACTIVE = new ModelSelection(AiProvider.OPENAI, "gpt-old", false);
    private static final ModelSelection CANDIDATE = new ModelSelection(AiProvider.GEMINI, "gemini-new", true);

    @Autowired
    AiSettingsService settings;

    @Autowired
    UserService userService;

    @Autowired
    JdbcClient jdbc;

    AppUser admin;
    AppUser other;

    @BeforeEach
    void reset() {
        // app_user CASCADE ai_settings va ai_settings_change'ni ham tozalaydi
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        admin = userService.upsertFromTelegram(tg(1, "Admin")).user();
        other = userService.upsertFromTelegram(tg(100, "Ali")).user();
    }

    @Test
    void missingRow_isRecreated_selectForEmpty() {
        jdbc.sql("DELETE FROM ai_settings").update();

        assertThat(settings.selectFor(admin)).isEmpty();
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);

        assertThat(settings.view().candidate()).isEqualTo(CANDIDATE);
    }

    @Test
    void selectFor_noActive_isEmpty() {
        assertThat(settings.selectFor(admin)).isEmpty();
    }

    @Test
    void selectFor_adminInTestMode_getsCandidate_othersGetActive() {
        setActive(OLD_ACTIVE);
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);
        settings.startTestMode(admin);

        assertThat(settings.selectFor(admin)).contains(CANDIDATE);
        assertThat(settings.selectFor(other)).contains(OLD_ACTIVE);
    }

    @Test
    void activate_beforeSuccessfulTest_throws() {
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);

        assertThatThrownBy(() -> settings.activate(admin)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tested_thenActivate_movesCandidateToActive_logsChange_turnsOffTestMode() {
        setActive(OLD_ACTIVE);
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);
        settings.startTestMode(admin);
        settings.markCandidateTested(CANDIDATE);

        ModelSelection active = settings.activate(admin);

        assertThat(active).isEqualTo(new ModelSelection(AiProvider.GEMINI, "gemini-new", false));
        AiSettingsView view = settings.view();
        assertThat(view.active()).isEqualTo(active);
        assertThat(view.candidate()).isNull();
        assertThat(view.candidateTestOk()).isFalse();
        Map<String, Object> change = jdbc.sql("SELECT * FROM ai_settings_change").query().singleRow();
        assertThat(change)
                .containsEntry("changed_by", admin.getId())
                .containsEntry("old_provider", "OPENAI")
                .containsEntry("old_model", "gpt-old")
                .containsEntry("new_provider", "GEMINI")
                .containsEntry("new_model", "gemini-new");
        assertThat(testMode(admin)).isFalse();
    }

    @Test
    void setCandidate_resetsTestOk() {
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);
        settings.markCandidateTested(CANDIDATE);
        assertThat(settings.view().candidateTestOk()).isTrue();

        settings.setCandidate(AiProvider.ANTHROPIC, "claude-x", admin);

        assertThat(settings.view().candidateTestOk()).isFalse();
    }

    @Test
    void cancelCandidate_turnsOffTestMode() {
        settings.setCandidate(CANDIDATE.provider(), CANDIDATE.model(), admin);
        settings.startTestMode(admin);

        settings.cancelCandidate(admin);

        assertThat(settings.view().candidate()).isNull();
        assertThat(testMode(admin)).isFalse();
    }

    private void setActive(ModelSelection active) {
        jdbc.sql("""
                        INSERT INTO ai_settings (id, active_provider, active_model, candidate_test_ok)
                        VALUES (1, :p, :m, false)
                        ON CONFLICT (id) DO UPDATE
                        SET active_provider = :p, active_model = :m
                        """)
                .param("p", active.provider().name())
                .param("m", active.model())
                .update();
    }

    private boolean testMode(AppUser user) {
        return jdbc.sql("SELECT ai_test_mode FROM app_user WHERE id = :id")
                .param("id", user.getId())
                .query(Boolean.class)
                .single();
    }

    private static User tg(long id, String firstName) {
        return User.builder().id(id).firstName(firstName).isBot(false).build();
    }
}
