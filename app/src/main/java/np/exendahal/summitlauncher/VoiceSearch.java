package np.exendahal.summitlauncher;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import java.util.List;

/**
 * Summit's own listening screen: a mic in the middle that swells with the voice, and the words as they are heard.
 * The TV's speech recogniser does the listening. OK ends the sentence, or listens again after a miss; Back closes.
 */
final class VoiceSearch extends Dialog implements RecognitionListener {
    /** How long the final words stay up before the result opens. */
    private static final int READ_MS = 500;

    private final HomeActivity host;
    private final boolean motion;
    private SpeechRecognizer recognizer;
    private View halo;
    private TextView words;
    private boolean listening;

    static boolean available(Context c) { return SpeechRecognizer.isRecognitionAvailable(c); }

    VoiceSearch(HomeActivity host) {
        super(host, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        this.host = host;
        motion = !"off".equals(Ui.motion(host));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        View v = host.getLayoutInflater().inflate(R.layout.dialog_voice, null); // the host's theme colours
        Ui.scaleText(v, Prefs.get(host).decimal(Prefs.TEXT_SCALE));
        setContentView(v);
        Window w = getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            if (motion) w.setWindowAnimations(android.R.style.Animation_Toast); // a plain fade
        }
        halo = v.findViewById(R.id.halo);
        words = v.findViewById(R.id.words);
        View mic = v.findViewById(R.id.mic);
        mic.setOnClickListener(x -> { if (listening) recognizer.stopListening(); else listen(); });
        mic.requestFocus();
        TvSource.fadeContent(host, 0f);
        listen();
    }

    private void listen() {
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(host);
        recognizer.setRecognitionListener(this);
        listening = true;
        halo.setVisibility(View.VISIBLE);
        words.setText(R.string.voice_prompt);
        recognizer.startListening(TvSource.speech().putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, host.getPackageName()));
    }

    @Override
    public void dismiss() {
        if (recognizer != null) recognizer.destroy();
        recognizer = null;
        TvSource.fadeContent(host, 1f);
        super.dismiss();
    }

    private static String first(Bundle b) {
        List<String> all = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return all == null || all.isEmpty() ? "" : all.get(0).trim();
    }

    /** @param level 0 (silence) to 1 */
    private void swell(float level) {
        if (!motion) return;
        halo.animate().scaleX(1f + 0.7f * level).scaleY(1f + 0.7f * level).setDuration(120);
    }

    @Override
    public void onRmsChanged(float db) { swell(Math.max(0f, Math.min(1f, db / 10f))); }

    @Override
    public void onPartialResults(Bundle b) {
        String s = first(b);
        if (!s.isEmpty()) words.setText(s);
    }

    @Override
    public void onResults(Bundle b) {
        String s = first(b);
        if (s.isEmpty()) { onError(SpeechRecognizer.ERROR_NO_MATCH); return; }
        listening = false;
        swell(0f);
        words.setText(s);
        words.postDelayed(() -> {
            if (!isShowing()) return; // closed with Back meanwhile
            dismiss();
            TvSource.voiceResult(host, s);
        }, READ_MS);
    }

    @Override
    public void onError(int error) {
        if (recognizer == null) return; // already closed
        listening = false;
        swell(0f);
        halo.setVisibility(View.INVISIBLE); // no glow: not listening
        switch (error) {
            case SpeechRecognizer.ERROR_NO_MATCH: case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                words.setText(R.string.voice_retry);
                break;
            case SpeechRecognizer.ERROR_NETWORK: case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: case SpeechRecognizer.ERROR_SERVER:
                words.setText(R.string.search_failed);
                break;
            default: // the recogniser does not serve other apps on this TV: use its own screen
                android.util.Log.w("VoiceSearch", "recogniser error " + error);
                dismiss();
                TvSource.voiceScreen(host);
        }
    }

    @Override public void onReadyForSpeech(Bundle b) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onEvent(int type, Bundle b) {}
}
