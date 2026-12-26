package com.adamk33n3r.runelite.watchdog;

import com.adamk33n3r.runelite.watchdog.notifications.SoundEffect;
import net.runelite.api.Preferences;
import net.runelite.api.SoundEffectVolume;
import net.runelite.api.gameval.VarPlayerID;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import javax.inject.Inject;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.Silent.class)
public class SoundEffectTest extends TestBase {
    private static final int SOUND_ID = 168;
    private static final int GAME_VOLUME = 50;
    private static final int MASTER_VOLUME = 50;

    @Mock
    Preferences preferences;

    @Inject
    SoundEffect soundEffect;

    @Before
    public void setUp() {
        when(this.client.getPreferences()).thenReturn(this.preferences);
        when(this.client.getVarpValue(VarPlayerID.OPTION_MASTER_VOLUME)).thenReturn(MASTER_VOLUME);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(this.clientThread).invokeLater(any(Runnable.class));
        this.soundEffect.setSoundID(SOUND_ID);
        this.soundEffect.setGain(10);
    }

    @Test
    public void plays_at_alert_volume_when_game_is_muted_by_default() {
        when(this.preferences.getSoundEffectVolume()).thenReturn(SoundEffectVolume.MUTED);

        this.soundEffect.fireForced(new String[0]);

        this.verifyPlayedAtAlertVolumeThenRestored(SoundEffectVolume.MUTED);
    }

    @Test
    public void does_not_play_when_respecting_game_mute_and_game_is_muted() {
        when(this.watchdogConfig.soundEffectRespectGameMute()).thenReturn(true);
        when(this.preferences.getSoundEffectVolume()).thenReturn(SoundEffectVolume.MUTED);

        this.soundEffect.fireForced(new String[0]);

        verify(this.client, never()).playSoundEffect(anyInt(), anyInt());
        verify(this.preferences, never()).setSoundEffectVolume(anyInt());
    }

    @Test
    public void plays_at_alert_volume_when_respecting_game_mute_and_game_is_not_muted() {
        when(this.watchdogConfig.soundEffectRespectGameMute()).thenReturn(true);
        when(this.preferences.getSoundEffectVolume()).thenReturn(GAME_VOLUME);

        this.soundEffect.fireForced(new String[0]);

        this.verifyPlayedAtAlertVolumeThenRestored(GAME_VOLUME);
    }

    @Test
    public void plays_at_alert_volume_when_master_volume_is_muted_by_default() {
        when(this.client.getVarpValue(VarPlayerID.OPTION_MASTER_VOLUME)).thenReturn(0);
        when(this.preferences.getSoundEffectVolume()).thenReturn(GAME_VOLUME);

        this.soundEffect.fireForced(new String[0]);

        this.verifyPlayedAtAlertVolumeThenRestored(GAME_VOLUME);
    }

    @Test
    public void does_not_play_when_respecting_game_mute_and_master_volume_is_muted() {
        when(this.watchdogConfig.soundEffectRespectGameMute()).thenReturn(true);
        when(this.client.getVarpValue(VarPlayerID.OPTION_MASTER_VOLUME)).thenReturn(0);
        when(this.preferences.getSoundEffectVolume()).thenReturn(GAME_VOLUME);

        this.soundEffect.fireForced(new String[0]);

        verify(this.client, never()).playSoundEffect(anyInt(), anyInt());
        verify(this.preferences, never()).setSoundEffectVolume(anyInt());
    }

    // Saved notifications are created by Gson, which skips the config constructor, and then get their members injected
    @Test
    public void respects_game_mute_when_loaded_from_a_saved_alert() {
        SoundEffect saved = this.clientGson.fromJson("{\"soundID\":168,\"gain\":10}", SoundEffect.class);
        this.watchdogPlugin.getInjector().injectMembers(saved);
        when(this.watchdogConfig.soundEffectRespectGameMute()).thenReturn(true);
        when(this.preferences.getSoundEffectVolume()).thenReturn(SoundEffectVolume.MUTED);

        saved.fireForced(new String[0]);

        verify(this.client, never()).playSoundEffect(anyInt(), anyInt());
    }

    private void verifyPlayedAtAlertVolumeThenRestored(int gameVolume) {
        InOrder order = inOrder(this.preferences, this.client);
        order.verify(this.preferences).setSoundEffectVolume(SoundEffectVolume.HIGH);
        order.verify(this.client).playSoundEffect(SOUND_ID, 0);
        order.verify(this.preferences).setSoundEffectVolume(gameVolume);
    }
}
