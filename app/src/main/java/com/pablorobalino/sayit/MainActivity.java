package com.pablorobalino.sayit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.pdf.PrintedPdfDocument;
import android.print.PrintManager;
import android.speech.tts.TextToSpeech;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.text.Editable;
import android.text.TextWatcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.text.Normalizer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.ByteArrayOutputStream;
import android.os.Handler;
import android.os.Looper;

public class MainActivity extends Activity {
    private static final int EXPORT_PHRASES = 4101, IMPORT_PHRASES = 4102;
    private static final int INK = 0xff171a25, MUTED = 0xff535a6b, PAPER = 0xfff5f6fa;
    private static final int BLUE = 0xff3949cb;
    private final List<Phrase> phrases = new ArrayList<>();
    private final List<String> categories = Arrays.asList("All", "Needs", "Words", "Food", "Health", "Feelings", "People", "Choices", "Activities", "Everyday", "Saved");
    private LinearLayout root;
    private Spinner filters, builderCategorySpinner;
    private TextView languageButton;
    private String language = "en", activeCategory = "All", activeTab = "board", builderCategory = "All", builderSearchQuery = "";
    private String currentEn = "", currentEs = "";
    private String currentSpeechText = "", primaryPhraseLanguage = "en", secondaryPhraseLanguage = "es-MX";
    private int boardIndex;
    private boolean cardAnimating, largeText, speakOnTap;
    private float speechRate;
    private LinearLayout flashcard;
    private PhraseIcon flashcardIcon;
    private TextView flashcardCategory, flashcardPhrase, flashcardTranslation, cardCounter;
    private TextView previousCard, nextCard, favoriteButton, copyButton, clearSearch, displayTextButton;
    private TextView composedMessage, composedCount;
    private Button undoMessageButton, clearMessageButton, speakMessageButton, copyMessageButton;
    private LinearLayout builderPhraseList;
    private final ArrayList<String> messageEnParts = new ArrayList<>(), messageEsParts = new ArrayList<>();
    private EditText searchInput;
    private EditText builderSearchInput;
    private String searchQuery = "";
    private final Set<String> favorites = new HashSet<>();
    private TextToSpeech tts;
    private boolean ttsReady;
    private Typeface materialSymbols;
    private Typeface materialSymbolsFilled;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        prefs = getSharedPreferences("sayit", MODE_PRIVATE);
        favorites.addAll(prefs.getStringSet("favorites", new HashSet<>()));
        materialSymbols = Typeface.createFromAsset(getAssets(), "fonts/material_symbols_rounded.ttf");
        materialSymbolsFilled = Typeface.createFromAsset(getAssets(), "fonts/material_symbols_rounded_filled.ttf");
        language = prefs.getString("language", "en");
        largeText = prefs.getBoolean("largeText", false);
        speakOnTap = prefs.getBoolean("speakOnTap", true);
        speechRate = prefs.getFloat("speechRate", 1.0f);
        primaryPhraseLanguage = prefs.getString("primaryPhraseLanguage", "en");
        secondaryPhraseLanguage = prefs.getString("secondaryPhraseLanguage", "es-MX");
        loadPhrases();
        applyStoredLanguagePacks();
        if (state != null) {
            activeTab = state.getString("activeTab", "board"); activeCategory = state.getString("activeCategory", "All");
            searchQuery = state.getString("searchQuery", ""); boardIndex = state.getInt("boardIndex", 0);
            currentEn = state.getString("currentEn", ""); currentEs = state.getString("currentEs", "");
            builderCategory = state.getString("builderCategory", "All"); builderSearchQuery = state.getString("builderSearchQuery", "");
            ArrayList<String> savedEn = state.getStringArrayList("messageEnParts"), savedEs = state.getStringArrayList("messageEsParts");
            if (savedEn != null && savedEs != null) { messageEnParts.addAll(savedEn); messageEsParts.addAll(savedEs); }
        }
        tts = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady) { tts.setLanguage(Locale.forLanguageTag(primaryPhraseLanguage)); tts.setSpeechRate(speechRate); }
        });
        buildScreen();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("activeTab", activeTab); out.putString("activeCategory", activeCategory); out.putString("searchQuery", searchQuery);
        out.putInt("boardIndex", boardIndex); out.putString("currentEn", currentEn); out.putString("currentEs", currentEs);
        out.putString("builderCategory", builderCategory); out.putString("builderSearchQuery", builderSearchQuery);
        out.putStringArrayList("messageEnParts", new ArrayList<>(messageEnParts)); out.putStringArrayList("messageEsParts", new ArrayList<>(messageEsParts));
        super.onSaveInstanceState(out);
    }

    private void loadPhrases() {
        String[][] seed = {
            {"Needs", "🆘", "I need help", "Necesito ayuda"}, {"Needs", "⏳", "Please wait", "Espera, por favor"},
            {"Needs", "🫷", "Please give me some space", "Dame un poco de espacio, por favor"}, {"Needs", "🧣", "I need a blanket", "Necesito una manta"},
            {"Needs", "☕", "I need a break", "Necesito un descanso"}, {"Needs", "🔋", "My device needs charging", "Necesito cargar mi dispositivo"},
            {"Needs", "🪑", "Help me sit down", "Ayúdame a sentarme"}, {"Needs", "🧍", "Help me stand up", "Ayúdame a ponerme de pie"},
            {"Needs", "📞", "Call someone I trust", "Llama a alguien de confianza"}, {"Needs", "🚪", "I need privacy", "Necesito privacidad"},
            {"Needs", "✋", "Please don't touch me", "Por favor, no me toques"}, {"Needs", "👀", "Move closer so I can see", "Acércate para que pueda verte"},
            {"Words", "🗣️", "I need", "Necesito"}, {"Words", "💭", "I want", "Quiero"},
            {"Words", "🚫", "I don't want", "No quiero"}, {"Words", "💗", "I feel", "Me siento"},
            {"Words", "🙋", "Can you", "¿Puedes"}, {"Words", "🆘", "help me", "ayudarme"},
            {"Words", "🥤", "water", "agua"}, {"Words", "🍽️", "food", "comida"},
            {"Words", "🚻", "the bathroom", "el baño"}, {"Words", "➕", "more", "más"},
            {"Words", "➖", "less", "menos"}, {"Words", "🛑", "stop", "para"},
            {"Words", "🙏", "please", "por favor"}, {"Words", "💬", "thank you", "gracias"},
            {"Words", "🔗", "and", "y"}, {"Words", "↔️", "but", "pero"},
            {"Words", "❓", "because", "porque"}, {"Words", "❔", "?", "?"}, {"Words", "❕", "!", "!"},
            {"Food", "🍽️", "I'm hungry", "Tengo hambre"}, {"Food", "🥤", "I'm thirsty", "Tengo sed"},
            {"Food", "💧", "I would like some water", "Quisiera agua"}, {"Food", "🧃", "I would like some juice", "Quisiera jugo"},
            {"Food", "☕", "I'd like a hot drink", "Quisiera algo caliente de beber"}, {"Food", "🍴", "I'd like something to eat", "Quisiera algo de comer"},
            {"Food", "➕", "A little more, please", "Un poco más, por favor"}, {"Food", "✅", "I'm finished eating", "Ya terminé de comer"},
            {"Food", "🚫", "I don't like this", "Esto no me gusta"}, {"Food", "🔄", "Can I have something different?", "¿Me das algo diferente?"},
            {"Health", "🚻", "I need the bathroom", "Necesito ir al baño"}, {"Health", "🛏️", "I need to rest", "Necesito descansar"},
            {"Health", "🌡️", "I'm in pain", "Tengo dolor"}, {"Health", "🤢", "I feel sick", "Me siento mal"},
            {"Health", "🌀", "I feel dizzy", "Tengo mareo"}, {"Health", "💊", "I need my medicine", "Necesito mi medicamento"},
            {"Health", "🩺", "I need a doctor", "Necesito un médico"}, {"Health", "🫁", "I'm having trouble breathing", "Me cuesta respirar"},
            {"Health", "🥵", "I'm too hot", "Tengo mucho calor"}, {"Health", "🥶", "I'm too cold", "Tengo mucho frío"},
            {"Health", "⚠️", "I have an allergy", "Tengo una alergia"}, {"Health", "📍", "It hurts here", "Me duele aquí"},
            {"Feelings", "😴", "I'm tired", "Tengo sueño"}, {"Feelings", "🙂", "I'm okay", "Estoy bien"},
            {"Feelings", "😟", "I'm worried", "Estoy preocupado/a"}, {"Feelings", "😨", "I'm scared", "Tengo miedo"},
            {"Feelings", "😢", "I'm sad", "Estoy triste"}, {"Feelings", "😊", "I'm happy", "Estoy feliz"},
            {"Feelings", "😠", "I'm upset", "Estoy molesto/a"}, {"Feelings", "😌", "I feel calm", "Me siento en calma"},
            {"Feelings", "🌪️", "I feel overwhelmed", "Me siento abrumado/a"}, {"Feelings", "🔇", "I need it to be quiet", "Necesito silencio"},
            {"People", "💬", "I want to talk", "Quiero hablar"}, {"People", "👂", "Please listen to me", "Por favor, escúchame"},
            {"People", "❤️", "I love you", "Te quiero"}, {"People", "👋", "Come here, please", "Ven, por favor"},
            {"People", "👁️", "Please face me when you speak", "Por favor, mírame al hablar"}, {"People", "🐢", "Please speak more slowly", "Habla más despacio, por favor"},
            {"People", "1️⃣", "Ask me one thing at a time", "Pregúntame una cosa a la vez"}, {"People", "⌛", "Give me time to answer", "Dame tiempo para responder"},
            {"People", "🙋", "Please let me answer", "Por favor, deja que responda"}, {"People", "🗣️", "Please don't speak for me", "Por favor, no hables por mí"},
            {"People", "📱", "I communicate with this app", "Me comunico con esta aplicación"}, {"People", "💬", "Please talk to me, not about me", "Por favor, háblame a mí, no sobre mí"},
            {"People", "✅", "I understand. I need time to answer.", "Entiendo. Necesito tiempo para responder."},
            {"People", "💡", "Please explain it another way", "Explícalo de otra manera, por favor"}, {"People", "👥", "I want to see my family", "Quiero ver a mi familia"},
            {"Choices", "✅", "Yes", "Sí"}, {"Choices", "❌", "No", "No"},
            {"Choices", "🤔", "I don't know", "No sé"}, {"Choices", "⏸️", "Not yet", "Todavía no"},
            {"Choices", "🛑", "Stop, please", "Para, por favor"}, {"Choices", "▶️", "Keep going", "Continúa"},
            {"Choices", "➕", "I want more", "Quiero más"}, {"Choices", "🏁", "I'm finished", "Ya terminé"},
            {"Choices", "☝️", "I want that one", "Quiero ese"}, {"Choices", "👎", "Not that one", "Ese no"},
            {"Choices", "🔄", "Something different, please", "Algo diferente, por favor"}, {"Choices", "👍", "That works for me", "Me parece bien"},
            {"Activities", "🎵", "I want music", "Quiero escuchar música"}, {"Activities", "📺", "I want to watch TV", "Quiero ver televisión"},
            {"Activities", "📖", "I want to read", "Quiero leer"}, {"Activities", "🌳", "I want to go outside", "Quiero salir"},
            {"Activities", "🚶", "I want to go for a walk", "Quiero salir a caminar"}, {"Activities", "📱", "I want my phone", "Quiero mi teléfono"},
            {"Activities", "🎮", "I want to play a game", "Quiero jugar"}, {"Activities", "🏠", "I want to go home", "Quiero ir a casa"},
            {"Everyday", "🙏", "Please", "Por favor"}, {"Everyday", "🙏", "Thank you", "Gracias"},
            {"Everyday", "💬", "Hello", "Hola"}, {"Everyday", "👋", "Goodbye", "Adiós"},
            {"Everyday", "🌅", "Good morning", "Buenos días"}, {"Everyday", "😔", "I'm sorry", "Lo siento"},
            {"Everyday", "🔁", "Please say that again", "Repítelo, por favor"}, {"Everyday", "❓", "What does that mean?", "¿Qué significa eso?"},
            {"Everyday", "🗓️", "What time is it?", "¿Qué hora es?"}, {"Everyday", "✨", "I have something to say", "Tengo algo que decir"}
        };
        for (String[] row : seed) phrases.add(new Phrase(row[0], row[1], row[2], row[3], false));
        try {
            JSONArray saved = new JSONArray(prefs.getString("custom", "[]"));
            for (int i = 0; i < saved.length(); i++) {
                JSONObject p = saved.getJSONObject(i);
                phrases.add(new Phrase(p.optString("category", "Everyday"), p.optString("emoji", "💬"), p.getString("en"), p.getString("es"), true));
            }
        } catch (Exception ignored) { }
    }

    private void buildScreen() {
        cancelCardAnimation();
        boolean landscape = isLandscape();
        LinearLayout shell = column(); shell.setBackgroundColor(PAPER);
        LinearLayout header = row(); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(18), dp(landscape ? 3 : 7), dp(18), dp(landscape ? 3 : 7));
        ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.sayit_logo); logo.setScaleType(ImageView.ScaleType.FIT_CENTER); logo.setContentDescription(language.equals("en") ? "Say It logo" : "Logotipo de Say It");
        header.addView(logo, params(landscape ? 42 : 46, landscape ? 42 : 46));
        LinearLayout brand = column(); brand.setGravity(Gravity.CENTER_VERTICAL); brand.setPadding(dp(landscape ? 10 : 8), 0, 0, 0);
        brand.addView(text("Say It", landscape ? 17 : 19, INK, true));
        LinearLayout attribution = row(); attribution.setGravity(Gravity.CENTER_VERTICAL);
        TextView offline = text(language.equals("en") ? "● OFFLINE" : "● SIN INTERNET", 8, MUTED, true); offline.setContentDescription(language.equals("en") ? "Works offline" : "Funciona sin conexión"); attribution.addView(offline);
        TextView websiteCredit = text("pablorobalino.com", landscape ? 9 : 10, BLUE, true); websiteCredit.setPadding(dp(5), 0, 0, 0); websiteCredit.setPaintFlags(websiteCredit.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        websiteCredit.setContentDescription(language.equals("en") ? "Open Pablo Robalino's website" : "Abrir el sitio web de Pablo Robalino"); websiteCredit.setClickable(true); websiteCredit.setFocusable(true); websiteCredit.setOnClickListener(v -> openWebsite()); websiteCredit.setVisibility(View.GONE);
        attribution.addView(websiteCredit); brand.addView(attribution);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        languageButton = text(language.equals("en") ? "English" : "Español", 12, BLUE, true); languageButton.setGravity(Gravity.CENTER); languageButton.setBackground(roundRect(0xffe9ebf3, 18));
        languageButton.setContentDescription(language.equals("en") ? "Language: English. Tap to switch to Spanish." : "Idioma: español. Toca para cambiar a inglés.");
        header.addView(languageButton, params(88, 48)); languageButton.setOnClickListener(v -> toggleLanguage());
        displayTextButton = text(language.equals("en") ? (largeText ? "Text −" : "Text +") : (largeText ? "Texto −" : "Texto +"), 11, BLUE, true); displayTextButton.setGravity(Gravity.CENTER); displayTextButton.setBackground(roundRect(0xffe9ebf3, 18));
        displayTextButton.setContentDescription(language.equals("en") ? (largeText ? "Use standard text size" : "Use larger text") : (largeText ? "Usar texto de tamaño normal" : "Aumentar el tamaño del texto"));
        header.addView(displayTextButton, params(66, 48));
        displayTextButton.setOnClickListener(v -> { largeText = !largeText; prefs.edit().putBoolean("largeText", largeText).apply(); buildScreen(); displayTextButton.announceForAccessibility(language.equals("en") ? (largeText ? "Larger text enabled" : "Standard text enabled") : (largeText ? "Texto más grande activado" : "Tamaño normal activado")); });
        shell.addView(header);

        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(PAPER);
        root = column(); root.setPadding(dp(landscape ? 16 : 22), dp(landscape ? 7 : 13), dp(landscape ? 16 : 22), dp(landscape ? 10 : 22)); scroll.addView(root);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        shell.addView(bottomNavigation());
        setContentView(shell);
        ViewCompat.setOnApplyWindowInsetsListener(shell, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(shell);

        if (activeTab.equals("builder")) buildMessageBuilderPage();
        else if (activeTab.equals("phrases")) buildMyPhrasesPage();
        else if (activeTab.equals("cards")) buildPrintPage();
        else if (activeTab.equals("about")) buildAboutPage();
        else buildBoardPage();
    }

    private boolean isLandscape() { return getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE; }

    private void buildBoardPage() {
        boolean landscape = isLandscape();
        LinearLayout leftPane = column(), rightPane = column(), content = row();
        if (landscape) {
            TextView heading = text(language.equals("en") ? "Pick a card" : "Elige una tarjeta", 21, INK, true); heading.setPadding(0, dp(3), 0, dp(4)); leftPane.addView(heading);
            TextView help = text(language.equals("en") ? "Choose a topic, then tap a card to hear it." : "Elige un tema y toca una tarjeta para escucharla.", 14, MUTED, false); help.setLineSpacing(dp(1), 1f); leftPane.addView(help, params(-1, -2));
            View gap = new View(this); leftPane.addView(gap, params(1, 7));
        } else {
            pageHeading(language.equals("en") ? "Choose what to say" : "Elige qué decir",
                    language.equals("en") ? "Choose a topic, then tap a card to hear it. Both languages are shown." : "Elige un tema y toca una tarjeta para escucharla. Se muestran los dos idiomas.");
        }
        LinearLayout topicArea = landscape ? leftPane : root;
        TextView topicLabel = text(language.equals("en") ? "Choose a topic" : "Elige un tema", 15, INK, true); topicLabel.setPadding(0, dp(landscape ? 0 : 4), 0, dp(4)); topicArea.addView(topicLabel);
        filters = new Spinner(this); filters.setContentDescription(language.equals("en") ? "Choose a topic to find phrases" : "Elige un tema para buscar frases");
        topicArea.addView(filters, params(-1, 54)); renderFilters();

        LinearLayout search = row(); search.setGravity(Gravity.CENTER_VERTICAL); search.setPadding(dp(12), 0, dp(10), 0); search.setBackground(roundRect(0xffffffff, 16));
        TextView searchIcon = materialLabel("search", 22, MUTED); searchIcon.setGravity(Gravity.CENTER); searchIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); search.addView(searchIcon, params(48, 48));
        searchInput = new EditText(this); searchInput.setSingleLine(true); searchInput.setTextSize(accessibleTextSize(15)); searchInput.setTextColor(INK); searchInput.setHintTextColor(MUTED);
        searchInput.setHint(language.equals("en") ? "Search in English or Spanish" : "Buscar en inglés o español"); searchInput.setBackgroundColor(0x00000000); searchInput.setPadding(dp(5), 0, dp(5), 0); searchInput.setText(searchQuery);
        search.addView(searchInput, new LinearLayout.LayoutParams(0, dp(48), 1));
        clearSearch = materialLabel("close", 20, MUTED); clearSearch.setGravity(Gravity.CENTER); clearSearch.setMinimumHeight(dp(48)); clearSearch.setMinimumWidth(dp(48)); clearSearch.setContentDescription(language.equals("en") ? "Clear search" : "Borrar búsqueda"); search.addView(clearSearch, params(48, 48));
        clearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE); clearSearch.setOnClickListener(v -> searchInput.setText(""));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { searchQuery = s.toString(); boardIndex = 0; clearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE); renderBoard(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        LinearLayout.LayoutParams searchParams = params(-1, 48); searchParams.topMargin = dp(landscape ? 6 : 10); (landscape ? leftPane : root).addView(search, searchParams);

        flashcard = column(); flashcard.setGravity(Gravity.CENTER); flashcard.setPadding(dp(landscape ? 14 : 22), dp(landscape ? 7 : 24), dp(landscape ? 14 : 22), dp(landscape ? 7 : 22)); flashcard.setMinimumHeight(dp(landscape ? 150 : 300));
        LinearLayout cardHeader = row(); cardHeader.setGravity(Gravity.CENTER_VERTICAL);
        flashcardCategory = text("", landscape ? 10 : 11, BLUE, true); flashcardCategory.setGravity(Gravity.CENTER_VERTICAL); flashcardCategory.setLetterSpacing(.1f); cardHeader.addView(flashcardCategory, new LinearLayout.LayoutParams(0, dp(landscape ? 34 : 44), 1));
        copyButton = materialLabel("content_copy", landscape ? 19 : 21, BLUE); copyButton.setGravity(Gravity.CENTER); copyButton.setBackground(roundRect(0xffe9ebf3, 16)); copyButton.setContentDescription(language.equals("en") ? "Copy this phrase" : "Copiar esta frase"); copyButton.setOnClickListener(v -> copyCurrentCard()); cardHeader.addView(copyButton, params(48, 48));
        favoriteButton = materialLabel("favorite_border", landscape ? 21 : 23, BLUE); favoriteButton.setGravity(Gravity.CENTER); favoriteButton.setBackground(roundRect(0xffe9ebf3, 16)); favoriteButton.setOnClickListener(v -> toggleFavoriteCurrent()); cardHeader.addView(favoriteButton, params(48, 48)); flashcard.addView(cardHeader, params(-1, 48));
        flashcardIcon = new PhraseIcon(this, phrases.get(0));
        flashcardPhrase = text("", landscape ? 24 : 30, INK, true); flashcardPhrase.setGravity(Gravity.CENTER); flashcardPhrase.setMaxLines(3); flashcardPhrase.setPadding(0, dp(3), 0, dp(landscape ? 4 : 8)); flashcard.addView(flashcardPhrase);
        flashcardTranslation = text("", landscape ? 14 : 17, MUTED, false); flashcardTranslation.setGravity(Gravity.CENTER); flashcardTranslation.setMaxLines(3); flashcard.addView(flashcardTranslation);
        TextView tapHint = text(language.equals("en") ? (speakOnTap ? "TAP CARD TO SPEAK" : "USE SPEAK BUTTON BELOW") : (speakOnTap ? "TOCA PARA HABLAR" : "USA EL BOTÓN HABLAR"), 10, BLUE, true); tapHint.setLetterSpacing(.1f); tapHint.setPadding(0, dp(landscape ? 5 : 18), 0, 0); flashcard.addView(tapHint);
        if (landscape) {
            flashcard.removeView(flashcardPhrase); flashcard.removeView(flashcardTranslation); flashcard.removeView(tapHint);
            LinearLayout cardBody = row(); cardBody.setGravity(Gravity.CENTER_VERTICAL);
            cardBody.addView(flashcardIcon, params(52, 52));
            LinearLayout message = column(); message.setGravity(Gravity.CENTER_VERTICAL); message.setPadding(dp(13), 0, 0, 0);
            message.addView(flashcardPhrase); message.addView(flashcardTranslation); message.addView(tapHint);
            cardBody.addView(message, new LinearLayout.LayoutParams(0, -2, 1)); flashcard.addView(cardBody, params(-1, -2));
        } else flashcard.addView(flashcardIcon, 1, params(76, 76));
        flashcard.setClickable(speakOnTap); flashcard.setFocusable(speakOnTap); flashcard.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        flashcard.setContentDescription(language.equals("en") ? (speakOnTap ? "Current phrase. Tap to speak." : "Current phrase. Use the Speak button below to hear it.") : (speakOnTap ? "Frase actual. Toca para escucharla." : "Frase actual. Usa el botón Hablar para escucharla."));
        flashcard.setOnClickListener(v -> { if (speakOnTap) speakCurrentCard(); });
        flashcard.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { view.setTag(new float[]{event.getX(), event.getY()}); return true; }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float[] start = (float[]) view.getTag(); float dx = event.getX() - start[0], dy = event.getY() - start[1];
                if (Math.abs(dx) >= dp(56) && Math.abs(dx) > Math.abs(dy)) changeCard(dx < 0 ? 1 : -1);
                else view.performClick();
                return true;
            }
            return true;
        });
        if (landscape) rightPane.addView(flashcard, params(-1, -2));
        else root.addView(flashcard, params(-1, -2));

        LinearLayout paging = row(); paging.setGravity(Gravity.CENTER); paging.setPadding(0, dp(landscape ? 4 : 15), 0, 0);
        previousCard = materialLabel("arrow_back", landscape ? 22 : 24, BLUE); previousCard.setGravity(Gravity.CENTER); previousCard.setBackground(roundRect(0xffe9ebf3, 18)); previousCard.setContentDescription(language.equals("en") ? "Previous card" : "Tarjeta anterior"); previousCard.setOnClickListener(v -> changeCard(-1)); paging.addView(previousCard, params(landscape ? 50 : 58, landscape ? 48 : 54));
        cardCounter = text("", 14, MUTED, true); cardCounter.setGravity(Gravity.CENTER); paging.addView(cardCounter, params(landscape ? 90 : 110, landscape ? 42 : 50));
        nextCard = materialLabel("arrow_forward", landscape ? 22 : 24, BLUE); nextCard.setGravity(Gravity.CENTER); nextCard.setBackground(roundRect(0xffe9ebf3, 18)); nextCard.setContentDescription(language.equals("en") ? "Next card" : "Tarjeta siguiente"); nextCard.setOnClickListener(v -> changeCard(1)); paging.addView(nextCard, params(landscape ? 50 : 58, landscape ? 48 : 54));
        if (landscape) {
            rightPane.addView(paging); addSpeakCardButton(rightPane, landscape); LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(0, -2, .9f); leftParams.rightMargin = dp(12); content.addView(leftPane, leftParams);
            content.addView(rightPane, new LinearLayout.LayoutParams(0, -2, 1.7f)); root.addView(content, params(-1, -2));
        } else { root.addView(paging); addSpeakCardButton(root, landscape); }
        renderBoard();
    }

    private void addSpeakCardButton(LinearLayout parent, boolean landscape) {
        Button button = actionButton(language.equals("en") ? "🔊  Speak this phrase" : "🔊  Hablar esta frase", true);
        button.setContentDescription(language.equals("en") ? "Speak the current phrase" : "Hablar la frase actual");
        LinearLayout.LayoutParams buttonParams = params(-1, landscape ? 48 : 54); buttonParams.topMargin = dp(landscape ? 6 : 8);
        parent.addView(button, buttonParams); button.setOnClickListener(v -> speakCurrentCard());
    }

    private void buildMessageBuilderPage() {
        pageHeading(language.equals("en") ? "Build a message" : "Crear un mensaje",
                language.equals("en") ? "1. Choose a topic.  2. Tap phrases to add them.  3. Tap Speak message." : "1. Elige un tema.  2. Toca frases para añadirlas.  3. Toca Hablar mensaje.");
        LinearLayout messagePanel = column(); messagePanel.setPadding(dp(16), dp(14), dp(16), dp(14)); messagePanel.setBackground(roundRect(0xffffffff, 18));
        LinearLayout messageHeader = row(); messageHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView messageTitle = text(language.equals("en") ? "Your message" : "Tu mensaje", 17, INK, true); messageHeader.addView(messageTitle, new LinearLayout.LayoutParams(0, -2, 1));
        composedCount = text("0", 13, BLUE, true); composedCount.setContentDescription(language.equals("en") ? "No cards added" : "No hay tarjetas añadidas"); messageHeader.addView(composedCount); messagePanel.addView(messageHeader);
        composedMessage = text("", 21, INK, true); composedMessage.setGravity(Gravity.CENTER_VERTICAL); composedMessage.setMinHeight(dp(76)); composedMessage.setPadding(dp(13), dp(12), dp(13), dp(12)); composedMessage.setLineSpacing(dp(3), 1f); composedMessage.setBackground(roundRect(0xfff1f3f9, 14)); composedMessage.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams previewParams = params(-1, -2); previewParams.topMargin = dp(10); messagePanel.addView(composedMessage, previewParams);
        LinearLayout editActions = row(); editActions.setPadding(0, dp(10), 0, 0);
        undoMessageButton = actionButton(language.equals("en") ? "Undo last" : "Deshacer última", false); clearMessageButton = actionButton(language.equals("en") ? "Clear all" : "Borrar todo", false);
        addBuilderAction(editActions, undoMessageButton); addBuilderAction(editActions, clearMessageButton); messagePanel.addView(editActions);
        undoMessageButton.setOnClickListener(v -> undoMessagePart()); clearMessageButton.setOnClickListener(v -> clearMessage());
        LinearLayout outputActions = row(); outputActions.setPadding(0, dp(8), 0, 0);
        speakMessageButton = actionButton(language.equals("en") ? "Speak message" : "Hablar mensaje", true); copyMessageButton = actionButton(language.equals("en") ? "Copy message" : "Copiar mensaje", false);
        addBuilderAction(outputActions, speakMessageButton); addBuilderAction(outputActions, copyMessageButton); messagePanel.addView(outputActions);
        speakMessageButton.setOnClickListener(v -> speakComposedMessage()); copyMessageButton.setOnClickListener(v -> copyComposedMessage());
        root.addView(messagePanel, params(-1, -2)); updateComposedMessage();

        TextView chooseTopic = text(language.equals("en") ? "Choose a topic" : "Elige un tema", 16, INK, true); chooseTopic.setPadding(0, dp(20), 0, dp(7)); root.addView(chooseTopic);
        builderCategorySpinner = new Spinner(this); builderCategorySpinner.setContentDescription(language.equals("en") ? "Choose a topic for message cards" : "Elige un tema para las tarjetas del mensaje");
        root.addView(builderCategorySpinner, params(-1, 54)); renderBuilderCategories();
        TextView searchLabel = text(language.equals("en") ? "Find a word or phrase" : "Busca una palabra o frase", 15, INK, true); searchLabel.setPadding(0, dp(14), 0, dp(6)); root.addView(searchLabel);
        builderSearchInput = new EditText(this); builderSearchInput.setSingleLine(true); builderSearchInput.setTextSize(accessibleTextSize(16)); builderSearchInput.setTextColor(INK); builderSearchInput.setHintTextColor(MUTED);
        builderSearchInput.setHint(language.equals("en") ? "Type here to search" : "Escribe aquí para buscar"); builderSearchInput.setContentDescription(language.equals("en") ? "Search message cards" : "Buscar tarjetas para el mensaje"); builderSearchInput.setBackground(roundRect(0xffffffff, 14)); builderSearchInput.setPadding(dp(14), 0, dp(14), 0);
        root.addView(builderSearchInput, params(-1, 54)); builderSearchInput.setText(builderSearchQuery);
        builderPhraseList = column(); LinearLayout.LayoutParams listParams = params(-1, -2); listParams.topMargin = dp(10); root.addView(builderPhraseList, listParams); renderBuilderPhraseList();
        builderSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { builderSearchQuery = s.toString(); renderBuilderPhraseList(); }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void addBuilderAction(LinearLayout row, Button button) {
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, dp(52), 1); actionParams.setMargins(dp(4), 0, dp(4), 0); row.addView(button, actionParams);
    }

    private void renderBuilderCategories() {
        if (builderCategorySpinner == null) return;
        builderCategorySpinner.setAdapter(categoryAdapter());
        builderCategorySpinner.setSelection(Math.max(0, categories.indexOf(builderCategory)), false);
        builderCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String category = categories.get(position);
                if (!category.equals(builderCategory)) { builderCategory = category; renderBuilderPhraseList(); }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private ArrayAdapter<String> categoryAdapter() {
        ArrayList<String> labels = new ArrayList<>(); for (String category : categories) labels.add(categoryLabel(category));
        return new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, labels) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View item = super.getView(position, convertView, parent); TextView label = item.findViewById(android.R.id.text1);
                if (label != null) { label.setTextColor(INK); label.setTextSize(accessibleTextSize(16)); label.setGravity(Gravity.CENTER_VERTICAL); label.setPadding(dp(13), 0, dp(13), 0); }
                return item;
            }
            @Override public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                View item = super.getDropDownView(position, convertView, parent); TextView label = item.findViewById(android.R.id.text1);
                if (label != null) { label.setTextColor(INK); label.setTextSize(accessibleTextSize(16)); label.setGravity(Gravity.CENTER_VERTICAL); label.setMinHeight(dp(52)); label.setPadding(dp(14), dp(8), dp(14), dp(8)); }
                return item;
            }
        };
    }

    private void renderBuilderPhraseList() {
        if (builderPhraseList == null) return;
        builderPhraseList.removeAllViews(); String query = normalized(builderSearchQuery); int count = 0;
        for (Phrase phrase : phrases) {
            boolean categoryMatch = builderCategory.equals("All") || (builderCategory.equals("Saved") ? favorites.contains(phrase.en) : phrase.category.equals(builderCategory));
            boolean searchMatch = query.isEmpty() || normalized(phrase.en).contains(query) || normalized(phrase.es).contains(query);
            if (categoryMatch && searchMatch) { addBuilderPhraseRow(phrase); count++; }
        }
        if (count == 0) {
            TextView empty = text(language.equals("en") ? "No cards found. Try another topic or search." : "No se encontraron tarjetas. Prueba otro tema o búsqueda.", 15, MUTED, false); empty.setPadding(dp(14), dp(18), dp(14), dp(18)); empty.setBackground(roundRect(0xffffffff, 15)); builderPhraseList.addView(empty, params(-1, -2));
        }
    }

    private void addBuilderPhraseRow(Phrase phrase) {
        LinearLayout item = row(); item.setGravity(Gravity.CENTER_VERTICAL); item.setPadding(dp(13), dp(8), dp(10), dp(8)); item.setBackground(roundRect(0xffffffff, 15)); item.setMinimumHeight(dp(76));
        LinearLayout labels = column(); labels.setGravity(Gravity.CENTER_VERTICAL); labels.addView(text(language.equals("en") ? phrase.en : phrase.es, 17, INK, true)); labels.addView(text(language.equals("en") ? phrase.es : phrase.en, 14, MUTED, false));
        item.addView(labels, new LinearLayout.LayoutParams(0, -2, 1)); TextView add = text(language.equals("en") ? "+  Add" : "+  Añadir", 14, BLUE, true); add.setGravity(Gravity.CENTER); add.setPadding(dp(6), 0, dp(6), 0); item.addView(add, params(-2, 52));
        item.setClickable(true); item.setFocusable(true); item.setContentDescription(language.equals("en") ? phrase.en + ". Spanish: " + phrase.es + ". Add to message." : phrase.es + ". Inglés: " + phrase.en + ". Añadir al mensaje.");
        item.setOnClickListener(v -> addPhraseToMessage(phrase, item)); LinearLayout.LayoutParams itemParams = params(-1, -2); itemParams.bottomMargin = dp(8); builderPhraseList.addView(item, itemParams);
    }

    private void updateComposedMessage() {
        if (composedMessage == null) return;
        String value = buildComposedMessage(language.equals("en") ? messageEnParts : messageEsParts); boolean hasMessage = !messageEnParts.isEmpty();
        composedMessage.setText(value.isEmpty() ? (language.equals("en") ? "Your message will appear here." : "Tu mensaje aparecerá aquí.") : value);
        composedMessage.setContentDescription(language.equals("en") ? (value.isEmpty() ? "Your message is empty." : "Message so far: " + value) : (value.isEmpty() ? "Tu mensaje está vacío." : "Mensaje hasta ahora: " + value));
        if (composedCount != null) { composedCount.setText(String.valueOf(messageEnParts.size())); composedCount.setContentDescription(language.equals("en") ? messageEnParts.size() + (messageEnParts.size() == 1 ? " card added" : " cards added") : messageEnParts.size() + (messageEnParts.size() == 1 ? " tarjeta añadida" : " tarjetas añadidas")); }
        if (undoMessageButton != null) undoMessageButton.setEnabled(hasMessage);
        if (clearMessageButton != null) clearMessageButton.setEnabled(hasMessage);
        if (speakMessageButton != null) speakMessageButton.setEnabled(hasMessage);
        if (copyMessageButton != null) copyMessageButton.setEnabled(hasMessage);
    }

    private String buildComposedMessage(List<String> parts) {
        StringBuilder message = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.trim().isEmpty()) continue;
            String token = part.trim(); boolean punctuation = token.matches("[.,!?;:]+");
            if (message.length() > 0 && !punctuation && message.charAt(message.length() - 1) != '¿' && message.charAt(message.length() - 1) != '¡') message.append(' ');
            message.append(token);
        }
        return message.toString().trim();
    }

    private void addPhraseToMessage(Phrase phrase, View source) {
        messageEnParts.add(phrase.en); messageEsParts.add(phrase.es); updateComposedMessage();
        if (source != null) source.announceForAccessibility(language.equals("en") ? "Added " + phrase.en + ". " + messageEnParts.size() + " cards in your message." : "Se añadió " + phrase.es + ". " + messageEnParts.size() + " tarjetas en tu mensaje.");
    }

    private void undoMessagePart() {
        if (messageEnParts.isEmpty()) return;
        messageEnParts.remove(messageEnParts.size() - 1); messageEsParts.remove(messageEsParts.size() - 1); updateComposedMessage();
    }

    private void clearMessage() { messageEnParts.clear(); messageEsParts.clear(); updateComposedMessage(); }

    private void speakComposedMessage() {
        String message = buildComposedMessage(language.equals("en") ? messageEnParts : messageEsParts); if (!message.isEmpty()) speak(message);
    }

    private void copyComposedMessage() {
        String message = buildComposedMessage(language.equals("en") ? messageEnParts : messageEsParts); if (message.isEmpty()) return;
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE); clipboard.setPrimaryClip(ClipData.newPlainText("Say It message", message));
        Toast.makeText(this, language.equals("en") ? "Message copied." : "Mensaje copiado.", Toast.LENGTH_SHORT).show();
    }

    private void buildMyPhrasesPage() {
        pageHeading(language.equals("en") ? "Make it yours" : "Personaliza tu tablero",
                language.equals("en") ? "Add phrases you use. Your choices stay on this device." : "Añade frases que uses. Se guardan en este dispositivo.");
        addSpeechPreferences();
        Button add = actionButton(language.equals("en") ? "＋  Add a phrase" : "＋  Añadir frase", true); root.addView(add, params(-1, 52)); add.setOnClickListener(v -> addPhraseDialog());
        LinearLayout backupActions = row(); backupActions.setPadding(0, dp(9), 0, dp(4));
        Button export = actionButton(language.equals("en") ? "Back up" : "Crear copia", false);
        Button importBackup = actionButton(language.equals("en") ? "Restore" : "Restaurar", false);
        LinearLayout.LayoutParams backupButtonParams = new LinearLayout.LayoutParams(0, dp(48), 1); backupButtonParams.rightMargin = dp(6); backupActions.addView(export, backupButtonParams);
        LinearLayout.LayoutParams restoreButtonParams = new LinearLayout.LayoutParams(0, dp(48), 1); restoreButtonParams.leftMargin = dp(6); backupActions.addView(importBackup, restoreButtonParams);
        root.addView(backupActions, params(-1, -2));
        export.setContentDescription(language.equals("en") ? "Back up your custom phrases and saved favorites" : "Crear una copia de tus frases y favoritas");
        importBackup.setContentDescription(language.equals("en") ? "Restore custom phrases and saved favorites from a backup" : "Restaurar frases y favoritas desde una copia");
        export.setOnClickListener(v -> exportPhraseBackup()); importBackup.setOnClickListener(v -> importPhraseBackup());
        TextView backupHint = text(language.equals("en") ? "Move your custom phrases and favorites to another device." : "Lleva tus frases y favoritas a otro dispositivo.", 12, MUTED, false); backupHint.setPadding(0, dp(3), 0, dp(7)); root.addView(backupHint);
        int count = 0; for (Phrase p : phrases) if (p.custom) count++;
        TextView section = text((language.equals("en") ? "YOUR PHRASES  ·  " : "TUS FRASES  ·  ") + count, 11, BLUE, true); section.setLetterSpacing(.08f); section.setPadding(0, dp(24), 0, dp(10)); root.addView(section);
        List<Phrase> custom = new ArrayList<>(); for (Phrase p : phrases) if (p.custom) custom.add(p);
        if (custom.isEmpty()) {
            LinearLayout empty = column(); empty.setGravity(Gravity.CENTER); empty.setPadding(dp(24), dp(25), dp(24), dp(25)); empty.setBackground(roundRect(0xffeef0f7, 18));
            TextView glyph = materialLabel("add_comment", 30, BLUE); glyph.setGravity(Gravity.CENTER); empty.addView(glyph);
            TextView message = text(language.equals("en") ? "Your personal phrases will appear here." : "Tus frases personales aparecerán aquí.", 15, MUTED, false); message.setGravity(Gravity.CENTER); message.setPadding(0, dp(10), 0, 0); empty.addView(message); root.addView(empty, params(-1, -2));
        } else {
            for (Phrase phrase : custom) addCustomPhraseRow(phrase);
        }
    }

    private void addSpeechPreferences() {
        LinearLayout panel = column(); panel.setPadding(dp(16), dp(15), dp(16), dp(15)); panel.setBackground(roundRect(0xffffffff, 18));
        TextView title = text(language.equals("en") ? "Speech controls" : "Controles de voz", 17, INK, true); panel.addView(title);
        TextView explanation = text(language.equals("en") ? "Choose when Say It speaks and how fast the voice sounds." : "Elige cuándo habla Say It y qué tan rápida suena la voz.", 14, MUTED, false); explanation.setLineSpacing(dp(2), 1f); explanation.setPadding(0, dp(4), 0, dp(10)); panel.addView(explanation);
        Button tapMode = actionButton("", false); tapMode.setMinHeight(dp(56));
        Runnable updateTapMode = () -> {
            tapMode.setText(language.equals("en") ? (speakOnTap ? "Card tap speaks: On" : "Card tap speaks: Off") : (speakOnTap ? "Hablar al tocar: Sí" : "Hablar al tocar: No"));
            tapMode.setContentDescription(language.equals("en")
                    ? (speakOnTap ? "Speak when a phrase card is tapped. Tap to turn off." : "Do not speak when a phrase card is tapped. Tap to turn on.")
                    : (speakOnTap ? "Hablar al tocar una tarjeta. Toca para desactivar." : "No hablar al tocar una tarjeta. Toca para activar."));
        };
        updateTapMode.run();
        tapMode.setOnClickListener(v -> {
            speakOnTap = !speakOnTap; prefs.edit().putBoolean("speakOnTap", speakOnTap).apply(); updateTapMode.run();
            tapMode.announceForAccessibility(language.equals("en") ? (speakOnTap ? "Speaking when a card is tapped is on." : "Speaking when a card is tapped is off.") : (speakOnTap ? "Hablar al tocar está activado." : "Hablar al tocar está desactivado."));
        });
        panel.addView(tapMode, params(-1, 56));
        TextView speedLabel = text(language.equals("en") ? "Speech speed" : "Velocidad de voz", 15, INK, true); speedLabel.setPadding(0, dp(14), 0, dp(2)); panel.addView(speedLabel);
        TextView speedValue = text(speechRateLabel(), 14, MUTED, false); panel.addView(speedValue);
        SeekBar speed = new SeekBar(this); speed.setMax(8); speed.setProgress(Math.max(0, Math.min(8, Math.round((speechRate - .6f) * 10))));
        speed.setContentDescription(language.equals("en") ? "Speech speed. Adjust from slower to faster." : "Velocidad de voz. Ajusta entre más lenta y más rápida.");
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                speechRate = .6f + progress * .1f; prefs.edit().putFloat("speechRate", speechRate).apply(); speedValue.setText(speechRateLabel());
                if (ttsReady) tts.setSpeechRate(speechRate);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        panel.addView(speed, params(-1, 54));
        LinearLayout speedEnds = row(); TextView slower = text(language.equals("en") ? "Slower" : "Más lenta", 12, MUTED, false); TextView faster = text(language.equals("en") ? "Faster" : "Más rápida", 12, MUTED, false); speedEnds.addView(slower, new LinearLayout.LayoutParams(0, -2, 1)); faster.setGravity(Gravity.RIGHT); speedEnds.addView(faster); panel.addView(speedEnds);
        addPhraseLanguageControls(panel);
        LinearLayout.LayoutParams panelParams = params(-1, -2); panelParams.bottomMargin = dp(12); root.addView(panel, panelParams);
    }

    private void addPhraseLanguageControls(LinearLayout panel) {
        TextView heading = text(language.equals("en") ? "Phrase languages" : "Idiomas de las frases", 16, INK, true); heading.setPadding(0, dp(18), 0, dp(4)); panel.addView(heading);
        TextView detail = text(language.equals("en") ? "Choose the language to speak and an optional translation." : "Elige el idioma para hablar y una traducción opcional.", 13, MUTED, false); panel.addView(detail);
        Button choose = actionButton((language.equals("en") ? "Choose: " : "Elegir: ") + languagePackName(primaryPhraseLanguage) + (secondaryPhraseLanguage.isEmpty() ? "" : " + " + languagePackName(secondaryPhraseLanguage)), false);
        choose.setContentDescription(language.equals("en") ? "Choose the main phrase language and optional translation language" : "Elige el idioma principal y una traducción opcional");
        LinearLayout.LayoutParams chooseParams = params(-1, 52); chooseParams.topMargin = dp(8); panel.addView(choose, chooseParams); choose.setOnClickListener(v -> choosePhraseLanguages());
        TextView downloadTitle = text(language.equals("en") ? "Download a language pack" : "Descargar un paquete de idioma", 15, INK, true); downloadTitle.setPadding(0, dp(14), 0, dp(5)); panel.addView(downloadTitle);
        addPackDownloadRow(panel, "zh-CN", "中文 · Mandarin Chinese");
        addPackDownloadRow(panel, "hi-IN", "हिन्दी · Hindi");
        addPackDownloadRow(panel, "ar", "العربية · Arabic");
        addPackDownloadRow(panel, "fr-FR", "Français · French");
        addPackDownloadRow(panel, "bn-BD", "বাংলা · Bengali");
        addPackDownloadRow(panel, "pt-BR", "Português · Portuguese");
        TextView reviewNote = text(language.equals("en") ? "New phrase packs are marked as drafts until fluent speakers review them." : "Los paquetes nuevos se marcan como borradores hasta que los revise una persona hablante del idioma.", 12, MUTED, false); reviewNote.setPadding(0, dp(5), 0, 0); panel.addView(reviewNote);
    }

    private void addPackDownloadRow(LinearLayout panel, String tag, String label) {
        LinearLayout line = row(); line.setGravity(Gravity.CENTER_VERTICAL); line.setPadding(dp(10), dp(5), dp(6), dp(5)); line.setBackground(roundRect(0xfff5f6fa, 13));
        TextView name = text(label, 14, INK, true); line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        Button action = actionButton(isLanguagePackInstalled(tag) ? (language.equals("en") ? "Ready" : "Lista") : (language.equals("en") ? "Download" : "Descargar"), false); action.setMinHeight(dp(44)); action.setEnabled(!isLanguagePackInstalled(tag)); line.addView(action, params(-2, 46));
        action.setOnClickListener(v -> downloadLanguagePack(tag, label, action));
        LinearLayout.LayoutParams rowParams = params(-1, -2); rowParams.topMargin = dp(5); panel.addView(line, rowParams);
    }

    private void choosePhraseLanguages() {
        List<String> installed = installedLanguageTags(); String[] names = new String[installed.size()];
        for (int i = 0; i < installed.size(); i++) names[i] = languagePackName(installed.get(i));
        new AlertDialog.Builder(this).setTitle(language.equals("en") ? "Main phrase language" : "Idioma principal")
                .setItems(names, (dialog, which) -> {
                    primaryPhraseLanguage = installed.get(which);
                    ArrayList<String> secondaryTags = new ArrayList<>(); ArrayList<String> secondaryLabels = new ArrayList<>();
                    secondaryLabels.add(language.equals("en") ? "No translation" : "Sin traducción");
                    for (int i = 0; i < installed.size(); i++) if (!installed.get(i).equals(primaryPhraseLanguage)) { secondaryTags.add(installed.get(i)); secondaryLabels.add(names[i]); }
                    new AlertDialog.Builder(this).setTitle(language.equals("en") ? "Also show" : "También mostrar")
                            .setItems(secondaryLabels.toArray(new String[0]), (d, selected) -> {
                                secondaryPhraseLanguage = selected == 0 ? "" : secondaryTags.get(selected - 1);
                                prefs.edit().putString("primaryPhraseLanguage", primaryPhraseLanguage).putString("secondaryPhraseLanguage", secondaryPhraseLanguage).apply();
                                if (ttsReady) tts.setLanguage(Locale.forLanguageTag(primaryPhraseLanguage));
                                activeCategory = "All"; boardIndex = 0; buildScreen();
                            }).show();
                }).show();
    }

    private List<String> installedLanguageTags() {
        ArrayList<String> tags = new ArrayList<>(); tags.add("en"); tags.add("es-MX");
        for (String tag : prefs.getStringSet("installedLanguagePacks", new HashSet<>())) if (!tags.contains(tag)) tags.add(tag);
        return tags;
    }

    private boolean isLanguagePackInstalled(String tag) { return tag.equals("en") || tag.equals("es-MX") || prefs.getStringSet("installedLanguagePacks", new HashSet<>()).contains(tag); }

    private String languagePackName(String tag) {
        if (tag.equals("en")) return "English"; if (tag.equals("es-MX")) return "Español (México)";
        try { return new JSONObject(prefs.getString("languagePack_" + tag, "{}")).optString("name", tag); } catch (Exception ignored) { return tag; }
    }

    private void downloadLanguagePack(String tag, String label, Button button) {
        button.setEnabled(false); button.setText(language.equals("en") ? "Loading…" : "Descargando…");
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://raw.githubusercontent.com/39ue9dire/sayit/main/language-packs/" + tag + ".json");
                connection = (HttpURLConnection) url.openConnection(); connection.setConnectTimeout(12000); connection.setReadTimeout(12000); connection.setRequestMethod("GET");
                if (connection.getResponseCode() != 200) throw new IllegalStateException("Pack unavailable");
                ByteArrayOutputStream output = new ByteArrayOutputStream(); byte[] buffer = new byte[4096]; int read;
                java.io.InputStream input = connection.getInputStream();
                try { while ((read = input.read(buffer)) != -1) { if (output.size() + read > 180000) throw new IllegalStateException("Pack too large"); output.write(buffer, 0, read); } } finally { input.close(); }
                String json = output.toString("UTF-8"); JSONObject pack = new JSONObject(json);
                if (!tag.equals(pack.optString("tag")) || pack.optJSONObject("translations") == null) throw new IllegalStateException("Invalid pack");
                new Handler(Looper.getMainLooper()).post(() -> {
                    HashSet<String> installed = new HashSet<>(prefs.getStringSet("installedLanguagePacks", new HashSet<>())); installed.add(tag);
                    prefs.edit().putString("languagePack_" + tag, json).putStringSet("installedLanguagePacks", installed).apply();
                    applyLanguagePack(pack); buildScreen();
                    Toast.makeText(this, language.equals("en") ? label + " pack downloaded for offline use." : "Paquete de " + label + " descargado para usar sin conexión.", Toast.LENGTH_LONG).show();
                });
            } catch (Exception error) {
                new Handler(Looper.getMainLooper()).post(() -> { button.setEnabled(true); button.setText(language.equals("en") ? "Retry" : "Reintentar"); Toast.makeText(this, language.equals("en") ? "Could not download this pack. Check your connection and try again." : "No se pudo descargar. Revisa tu conexión e inténtalo otra vez.", Toast.LENGTH_LONG).show(); });
            } finally { if (connection != null) connection.disconnect(); }
        }).start();
    }

    private void applyStoredLanguagePacks() {
        for (String tag : prefs.getStringSet("installedLanguagePacks", new HashSet<>())) {
            try { applyLanguagePack(new JSONObject(prefs.getString("languagePack_" + tag, "{}"))); } catch (Exception ignored) { }
        }
        if (!isLanguagePackInstalled(primaryPhraseLanguage)) primaryPhraseLanguage = "en";
        if (!secondaryPhraseLanguage.isEmpty() && !isLanguagePackInstalled(secondaryPhraseLanguage)) secondaryPhraseLanguage = "es-MX";
    }

    private void applyLanguagePack(JSONObject pack) {
        String tag = pack.optString("tag"); JSONObject translations = pack.optJSONObject("translations"); if (translations == null) return;
        for (Phrase phrase : phrases) { String translated = translations.optString(phrase.id, ""); if (!translated.isEmpty()) phrase.translations.put(tag, translated); }
    }

    private String speechRateLabel() {
        return language.equals("en") ? String.format(Locale.US, "%.1fx", speechRate) : String.format(Locale.US, "%.1fx", speechRate).replace('.', ',');
    }

    private void buildPrintPage() {
        pageHeading(language.equals("en") ? "Print your cards" : "Imprime tus tarjetas",
                language.equals("en") ? "Keep a paper copy nearby, even when your device is off." : "Ten una copia en papel a mano, aunque tu dispositivo esté apagado.");
        LinearLayout preview = column(); preview.setPadding(dp(18), dp(18), dp(18), dp(18)); preview.setBackground(roundRect(0xffe5f0eb, 20));
        LinearLayout row = this.row(); row.setGravity(Gravity.CENTER_VERTICAL);
        Phrase help = phrases.get(0); PhraseIcon icon = new PhraseIcon(this, help); row.addView(icon, params(48, 48));
        LinearLayout sample = column(); sample.setPadding(dp(13), 0, 0, 0);
        sample.addView(text(help.translation(primaryPhraseLanguage), 17, INK, true));
        sample.addView(text(secondaryPhraseLanguage.isEmpty() ? "" : help.translation(secondaryPhraseLanguage), 13, MUTED, false)); row.addView(sample);
        preview.addView(row); root.addView(preview, params(-1, -2));
        int printableCount = printablePhrases().size(); int pages = (printableCount + 7) / 8;
        LinearLayout details = row(); details.setGravity(Gravity.CENTER_VERTICAL); details.setPadding(0, dp(20), 0, dp(8));
        TextView count = materialLabel("grid_view", 21, BLUE); count.setGravity(Gravity.CENTER); details.addView(count, params(36, 36));
        details.addView(text(printableCount + (language.equals("en") ? " cards · " : " tarjetas · ") + pages + (language.equals("en") ? " pages" : " páginas"), 15, INK, true)); root.addView(details);
        TextView note = text(language.equals("en") ? "Each card includes English and Spanish. Choose Print cards to open your device’s print options." : "Cada tarjeta incluye inglés y español. Toca Imprimir para ver las opciones de tu dispositivo.", 14, MUTED, false); note.setLineSpacing(dp(3), 1f); root.addView(note);
        Button print = actionButton(language.equals("en") ? "▤  Print cards" : "▤  Imprimir tarjetas", true); LinearLayout.LayoutParams p = params(-1, 54); p.topMargin = dp(22); root.addView(print, p); print.setOnClickListener(v -> printCards());

        LinearLayout credit = row(); credit.setGravity(Gravity.CENTER); credit.setPadding(dp(4), dp(8), dp(4), dp(8)); credit.setClipChildren(false); credit.setClipToPadding(false);
        ImageView signature = new ImageView(this); signature.setImageResource(R.drawable.pablo_signature); signature.setScaleType(ImageView.ScaleType.FIT_CENTER);
        signature.setAdjustViewBounds(true); signature.setContentDescription(language.equals("en") ? "Pablo Robalino's signature" : "Firma de Pablo Robalino"); credit.addView(signature, params(154, 55));
        TextView about = text(language.equals("en") ? "About Pablo" : "Sobre Pablo", 14, MUTED, false); about.setGravity(Gravity.CENTER_VERTICAL); about.setPadding(dp(12), 0, 0, 0); credit.addView(about, params(-2, 55));
        credit.setContentDescription(language.equals("en") ? "About the creator" : "Acerca del creador"); credit.setClickable(true); credit.setFocusable(true);
        credit.setOnClickListener(v -> { activeTab = "about"; buildScreen(); }); LinearLayout.LayoutParams creditParams = params(-1, 76); creditParams.topMargin = dp(20); root.addView(credit, creditParams);
    }

    private void buildAboutPage() {
        pageHeading(language.equals("en") ? "About the creator" : "Sobre el creador",
                language.equals("en") ? "A little about the person behind Say It." : "Un poco sobre quien creó Say It.");
        ImageView signature = new ImageView(this); signature.setImageResource(R.drawable.pablo_signature); signature.setScaleType(ImageView.ScaleType.FIT_CENTER);
        signature.setContentDescription(language.equals("en") ? "Pablo Robalino's signature" : "Firma de Pablo Robalino");
        LinearLayout.LayoutParams signatureParams = params(isLandscape() ? 260 : 290, isLandscape() ? 92 : 104); signatureParams.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(signature, signatureParams);

        TextView bio = text("I’m Pablo Robalino, a 13-year-old visual designer and web developer exploring how thoughtful technology can help people and communities.", 16, INK, false);
        bio.setLineSpacing(dp(4), 1f); bio.setPadding(0, dp(15), 0, dp(16)); root.addView(bio, params(-1, -2));

        LinearLayout faithCard = column(); faithCard.setPadding(dp(16), dp(15), dp(16), dp(15)); faithCard.setBackground(roundRect(0xffeef0f7, 16));
        TextView faithHeading = text(language.equals("en") ? "FAITH IN PRACTICE" : "FE EN ACCIÓN", 12, BLUE, true); faithCard.addView(faithHeading);
        TextView faithText = text(language.equals("en")
                ? "I follow Jesus, and my faith calls me to love my neighbor through practical service. Say It is one way I’m learning to do that, by supporting communication, choice, and dignity."
                : "Sigo a Jesús, y mi fe me llama a amar al prójimo mediante el servicio práctico. Say It es una forma de vivirlo, apoyando la comunicación, la autonomía y la dignidad.", 14, INK, false);
        faithText.setLineSpacing(dp(3), 1f); LinearLayout.LayoutParams faithTextParams = params(-1, -2); faithTextParams.topMargin = dp(8); faithCard.addView(faithText, faithTextParams);
        TextView verse = text(language.equals("en")
                ? "“Let us not love in word, neither in tongue; but in deed and in truth.”"
                : "“No amemos de palabra ni de lengua, sino de obra y en verdad.”", 14, INK, false);
        verse.setTypeface(Typeface.create("serif", Typeface.ITALIC)); verse.setLineSpacing(dp(3), 1f); LinearLayout.LayoutParams verseParams = params(-1, -2); verseParams.topMargin = dp(12); faithCard.addView(verse, verseParams);
        TextView citation = text(language.equals("en") ? "1 John 3:18 · KJV" : "1 Juan 3:18 · RV1909", 11, BLUE, true); LinearLayout.LayoutParams citationParams = params(-1, -2); citationParams.topMargin = dp(7); faithCard.addView(citation, citationParams);
        LinearLayout.LayoutParams faithCardParams = params(-1, -2); faithCardParams.topMargin = dp(5); faithCardParams.bottomMargin = dp(12); root.addView(faithCard, faithCardParams);

        TextView website = text("pablorobalino.com", 16, BLUE, true); website.setPaintFlags(website.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        website.setContentDescription(language.equals("en") ? "Open pablorobalino.com" : "Abrir pablorobalino.com"); website.setClickable(true); website.setFocusable(true);
        website.setOnClickListener(v -> openWebsite());
        root.addView(website, params(-1, 44));

        Button back = actionButton(language.equals("en") ? "←  Back to print cards" : "←  Volver a tarjetas", false);
        LinearLayout.LayoutParams backParams = params(-1, 50); backParams.topMargin = dp(22); root.addView(back, backParams);
        back.setOnClickListener(v -> { activeTab = "cards"; buildScreen(); });
    }

    private void pageHeading(String title, String subtitle) {
        TextView heading = text(title, 27, INK, true); heading.setPadding(0, dp(8), 0, dp(8)); root.addView(heading);
        TextView detail = text(subtitle, 15, MUTED, false); detail.setLineSpacing(dp(2), 1f); root.addView(detail, params(-1, -2));
        View gap = new View(this); root.addView(gap, params(1, 18));
    }

    private void addCustomPhraseRow(Phrase phrase) {
        LinearLayout item = row(); item.setGravity(Gravity.CENTER_VERTICAL); item.setPadding(dp(12), dp(10), dp(8), dp(10)); item.setBackground(roundRect(0xffeef0f7, 16));
        PhraseIcon icon = new PhraseIcon(this, phrase); item.addView(icon, params(40, 40));
        LinearLayout labels = column(); labels.setPadding(dp(11), 0, dp(5), 0); labels.addView(text(language.equals("en") ? phrase.en : phrase.es, 15, INK, true)); labels.addView(text(language.equals("en") ? phrase.es : phrase.en, 12, MUTED, false));
        item.addView(labels, new LinearLayout.LayoutParams(0, -2, 1)); item.setOnClickListener(v -> speak(language.equals("en") ? phrase.en : phrase.es));
        TextView remove = materialLabel("delete", 21, MUTED); remove.setGravity(Gravity.CENTER); remove.setContentDescription(language.equals("en") ? "Remove " + phrase.en : "Eliminar " + phrase.es); remove.setBackground(roundRect(0xfff5f6fa, 13));
        item.addView(remove, params(48, 48)); remove.setOnClickListener(v -> editPhraseDialog(phrase));
        LinearLayout.LayoutParams p = params(-1, -2); p.bottomMargin = dp(9); root.addView(item, p);
    }

    private LinearLayout bottomNavigation() {
        int inset = isLandscape() ? 3 : 4;
        LinearLayout bar = row(); bar.setGravity(Gravity.CENTER); bar.setPadding(dp(10), dp(inset), dp(10), dp(inset)); bar.setBackgroundColor(0xffffffff);
        addNavItem(bar, "board", "record_voice_over", language.equals("en") ? "Speak" : "Hablar");
        addNavItem(bar, "builder", "edit_note", language.equals("en") ? "Message" : "Mensaje");
        addNavItem(bar, "phrases", "edit_note", language.equals("en") ? "Phrases" : "Frases");
        addNavItem(bar, "cards", "print", language.equals("en") ? "Print" : "Imprimir");
        return bar;
    }

    private void addNavItem(LinearLayout bar, String id, String glyph, String label) {
        boolean landscape = isLandscape(), selected = activeTab.equals(id); LinearLayout item = new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER); item.setPadding(dp(3), dp(3), dp(3), dp(3)); item.setBackground(roundRect(selected ? 0xffe9ebf3 : 0xffffffff, 16));
        TextView icon = materialLabel(glyph, landscape ? 20 : 22, selected ? BLUE : MUTED); icon.setGravity(Gravity.CENTER); item.addView(icon, params(-1, landscape ? 23 : 26));
        TextView title = text(label, landscape ? 11 : 12, selected ? BLUE : MUTED, selected); title.setGravity(Gravity.CENTER); title.setSingleLine(true); title.setEllipsize(android.text.TextUtils.TruncateAt.END); item.addView(title, params(-1, 20));
        String accessibleLabel = id.equals("builder") ? (language.equals("en") ? "Build a message" : "Crear un mensaje") : id.equals("phrases") ? (language.equals("en") ? "My phrases" : "Mis frases") : id.equals("board") ? (language.equals("en") ? "Speak a phrase" : "Hablar una frase") : (language.equals("en") ? "Print cards" : "Imprimir tarjetas");
        item.setContentDescription(accessibleLabel); item.setClickable(true); item.setFocusable(true); item.setSelected(selected);
        item.setOnClickListener(v -> { activeTab = id; buildScreen(); });
        bar.addView(item, new LinearLayout.LayoutParams(0, dp(landscape ? 56 : 64), 1));
    }

    private TextView materialLabel(String symbol, int size, int color) {
        TextView view = text(symbol, size, color, false); view.setTypeface(materialSymbols); view.setFontFeatureSettings("'liga' 1"); return view;
    }

    private void openWebsite() {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://pablorobalino.com"))); }
        catch (Exception e) { Toast.makeText(this, language.equals("en") ? "No browser is available." : "No hay un navegador disponible.", Toast.LENGTH_SHORT).show(); }
    }

    private void renderFilters() {
        if (filters == null) return;
        filters.setAdapter(categoryAdapter()); filters.setSelection(Math.max(0, categories.indexOf(activeCategory)), false);
        filters.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String category = categories.get(position);
                if (!category.equals(activeCategory)) { cancelCardAnimation(); activeCategory = category; boardIndex = 0; renderBoard(); }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void renderBoard() {
        List<Phrase> visible = visiblePhrases();
        if (visible.isEmpty()) {
            currentEn = ""; currentEs = ""; currentSpeechText = ""; flashcardIcon.setVisibility(View.GONE); favoriteButton.setVisibility(View.GONE); copyButton.setVisibility(View.GONE);
            flashcardCategory.setText(language.equals("en") ? "NO MATCHES" : "SIN RESULTADOS");
            flashcardPhrase.setText(language.equals("en") ? "No phrases found" : "No se encontraron frases");
            flashcardTranslation.setText(language.equals("en") ? "Try another search or category." : "Prueba otra búsqueda o categoría.");
            flashcard.setContentDescription(language.equals("en") ? "No phrases found. Try another search or category." : "No se encontraron frases. Prueba otra búsqueda o categoría.");
            cardCounter.setContentDescription(language.equals("en") ? "No cards" : "No hay tarjetas");
            cardCounter.setText("0  /  0"); previousCard.setEnabled(false); nextCard.setEnabled(false); previousCard.setAlpha(.35f); nextCard.setAlpha(.35f);
            return;
        }
        flashcardIcon.setVisibility(View.VISIBLE); favoriteButton.setVisibility(View.VISIBLE);
        boardIndex = Math.max(0, Math.min(boardIndex, visible.size() - 1));
        Phrase phrase = visible.get(boardIndex);
        currentEn = phrase.en; currentEs = phrase.es;
        currentSpeechText = phrase.translation(primaryPhraseLanguage);
        flashcard.setBackground(roundRect(tileColor(phrase.category), 24));
        flashcardIcon.setPhrase(phrase);
        flashcardCategory.setText(categoryLabel(phrase.category).toUpperCase(Locale.ROOT));
        flashcardPhrase.setText(currentSpeechText);
        String secondaryText = secondaryPhraseLanguage.isEmpty() ? "" : phrase.translation(secondaryPhraseLanguage);
        flashcardTranslation.setText(secondaryText);
        copyButton.setVisibility(View.VISIBLE);
        String primaryPhrase = currentSpeechText;
        String secondaryPhrase = secondaryText;
        String positionLabel = language.equals("en") ? ("Card " + (boardIndex + 1) + " of " + visible.size()) : ("Tarjeta " + (boardIndex + 1) + " de " + visible.size());
        flashcard.setContentDescription(primaryPhrase + (secondaryPhrase.isEmpty() ? "" : ". " + languagePackName(secondaryPhraseLanguage) + ": " + secondaryPhrase) + ". " + positionLabel + ". " + (language.equals("en") ? "Double tap to speak." : "Toca dos veces para hablar."));
        cardCounter.setContentDescription(positionLabel);
        boolean saved = favorites.contains(phrase.en);
        favoriteButton.setText(saved ? "favorite" : "favorite_border");
        favoriteButton.setTypeface(saved ? materialSymbolsFilled : materialSymbols);
        favoriteButton.setContentDescription(language.equals("en") ? (saved ? "Remove from saved phrases" : "Save this phrase") : (saved ? "Quitar de frases guardadas" : "Guardar esta frase"));
        copyButton.setContentDescription(language.equals("en") ? "Copy " + primaryPhrase : "Copiar " + primaryPhrase);
        cardCounter.setText((boardIndex + 1) + "  /  " + visible.size());
        boolean canBrowse = visible.size() > 1;
        previousCard.setEnabled(canBrowse); previousCard.setAlpha(canBrowse ? 1f : .35f);
        nextCard.setEnabled(canBrowse); nextCard.setAlpha(canBrowse ? 1f : .35f);
    }

    private void changeCard(int direction) {
        if (cardAnimating) return;
        List<Phrase> visible = visiblePhrases();
        if (visible.size() < 2) return;
        cardAnimating = true;
        float directionX = direction > 0 ? -dp(36) : dp(36);
        flashcard.animate().translationX(directionX).alpha(0f).setDuration(130).withEndAction(() -> {
            boardIndex = Math.floorMod(boardIndex + direction, visible.size());
            renderBoard();
            flashcard.setTranslationX(-directionX); flashcard.setAlpha(0f);
            flashcard.animate().translationX(0).alpha(1f).setDuration(180).withEndAction(() -> cardAnimating = false).start();
        }).start();
    }
    private void cancelCardAnimation() {
        if (cardAnimating && flashcard != null) { flashcard.animate().cancel(); flashcard.setTranslationX(0); flashcard.setAlpha(1f); cardAnimating = false; }
    }
    private void speakCurrentCard() { speak(currentSpeechText, primaryPhraseLanguage); }
    private void copyCurrentCard() {
        String value = currentSpeechText;
        if (value.isEmpty()) return;
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Say It phrase", value));
        Toast.makeText(this, language.equals("en") ? "Phrase copied." : "Frase copiada.", Toast.LENGTH_SHORT).show();
    }
    private List<Phrase> visiblePhrases() {
        List<Phrase> visible = new ArrayList<>(); String query = normalized(searchQuery);
        for (Phrase phrase : phrases) {
            boolean categoryMatch = activeCategory.equals("All") || (activeCategory.equals("Saved") ? favorites.contains(phrase.en) : phrase.category.equals(activeCategory));
            boolean hasPrimary = !phrase.translation(primaryPhraseLanguage).isEmpty();
            boolean searchMatch = query.isEmpty() || phrase.translations.values().stream().anyMatch(value -> normalized(value).contains(query));
            if (categoryMatch && searchMatch && hasPrimary) visible.add(phrase);
        }
        return visible;
    }
    private String normalized(String value) { return Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "").trim(); }
    private void toggleFavoriteCurrent() {
        if (currentEn.isEmpty()) return;
        boolean nowSaved;
        if (favorites.remove(currentEn)) nowSaved = false; else { favorites.add(currentEn); nowSaved = true; }
        prefs.edit().putStringSet("favorites", new HashSet<>(favorites)).apply();
        renderBoard();
        favoriteButton.announceForAccessibility(language.equals("en") ? (nowSaved ? "Added to saved phrases" : "Removed from saved phrases") : (nowSaved ? "Añadida a frases guardadas" : "Quitada de frases guardadas"));
    }

    private void toggleLanguage() { language = language.equals("en") ? "es" : "en"; prefs.edit().putString("language", language).apply(); if (ttsReady) tts.setLanguage(language.equals("en") ? Locale.US : new Locale("es", "MX")); buildScreen(); languageButton.announceForAccessibility(language.equals("en") ? "Language changed to English" : "Idioma cambiado a español"); }
    private void speak(String value) { speak(value, language.equals("en") ? "en-US" : "es-MX"); }
    private void speak(String value, String localeTag) {
        if (!ttsReady) { Toast.makeText(this, language.equals("en") ? "Speech is not available on this device." : "La voz no está disponible en este dispositivo.", Toast.LENGTH_SHORT).show(); return; }
        int languageStatus = tts.setLanguage(Locale.forLanguageTag(localeTag));
        if (languageStatus == TextToSpeech.LANG_MISSING_DATA || languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(this, language.equals("en") ? "This device has no speech voice for that language. The phrase is still available as text." : "Este dispositivo no tiene voz para ese idioma. La frase sigue disponible como texto.", Toast.LENGTH_LONG).show(); return;
        }
        tts.setSpeechRate(speechRate); tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "sayit-phrase");
    }

    private void addPhraseDialog() {
        LinearLayout form = column(); form.setPadding(dp(22), dp(8), dp(22), 0);
        EditText en = edit(language.equals("en") ? "Phrase in English" : "Frase en inglés"); EditText es = edit(language.equals("en") ? "Phrase in Spanish" : "Frase en español");
        form.addView(en); form.addView(es); EditText cat = edit(language.equals("en") ? "Category: Needs, Food, Health, Feelings, People, Choices or Activities" : "Categoría: Needs, Food, Health, Feelings, People, Choices o Activities"); form.addView(cat);
        new AlertDialog.Builder(this).setTitle(language.equals("en") ? "Add a phrase" : "Añadir una frase").setView(form).setNegativeButton(language.equals("en") ? "Cancel" : "Cancelar", null).setPositiveButton(language.equals("en") ? "Add" : "Añadir", (d, w) -> {
            if (en.getText().toString().trim().isEmpty() || es.getText().toString().trim().isEmpty()) { Toast.makeText(this, language.equals("en") ? "Add both translations to save." : "Añade las dos traducciones.", Toast.LENGTH_SHORT).show(); return; }
            String category = normalizeCategory(cat.getText().toString()); phrases.add(new Phrase(category, "💬", en.getText().toString().trim(), es.getText().toString().trim(), true)); saveCustom(); activeCategory = "All"; buildScreen();
        }).show();
    }

    private void editPhraseDialog(Phrase phrase) {
        new AlertDialog.Builder(this).setTitle(language.equals("en") ? "Remove this phrase?" : "¿Eliminar esta frase?").setMessage((language.equals("en") ? phrase.en : phrase.es)).setNegativeButton(language.equals("en") ? "Keep" : "Conservar", null).setPositiveButton(language.equals("en") ? "Remove" : "Eliminar", (d, w) -> { phrases.remove(phrase); saveCustom(); buildScreen(); }).show();
    }
    private void saveCustom() {
        JSONArray arr = new JSONArray();
        try { for (Phrase p : phrases) if (p.custom) { JSONObject o = new JSONObject(); o.put("category", p.category); o.put("emoji", p.emoji); o.put("en", p.en); o.put("es", p.es); arr.put(o); } } catch (Exception ignored) { }
        prefs.edit().putString("custom", arr.toString()).apply();
    }

    private void exportPhraseBackup() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "sayit-phrases.json");
        startActivityForResult(intent, EXPORT_PHRASES);
    }

    private void importPhraseBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, IMPORT_PHRASES);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == EXPORT_PHRASES) {
                JSONObject backup = new JSONObject(); backup.put("format", "sayit-phrases"); backup.put("version", 1);
                JSONArray custom = new JSONArray();
                for (Phrase phrase : phrases) if (phrase.custom) { JSONObject item = new JSONObject(); item.put("category", phrase.category); item.put("emoji", phrase.emoji); item.put("en", phrase.en); item.put("es", phrase.es); custom.put(item); }
                JSONArray saved = new JSONArray(); for (String favorite : favorites) saved.put(favorite);
                backup.put("customPhrases", custom); backup.put("favorites", saved);
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new IllegalStateException("Could not open the selected file");
                    output.write(backup.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                Toast.makeText(this, language.equals("en") ? "Backup saved." : "Copia guardada.", Toast.LENGTH_SHORT).show();
            } else if (requestCode == IMPORT_PHRASES) {
                StringBuilder json = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri), StandardCharsets.UTF_8))) { String line; while ((line = reader.readLine()) != null) json.append(line); }
                JSONObject backup = new JSONObject(json.toString());
                if (!"sayit-phrases".equals(backup.optString("format"))) throw new IllegalArgumentException("Not a Say It backup");
                JSONArray savedPhrases = backup.optJSONArray("customPhrases");
                int added = 0;
                if (savedPhrases != null) for (int i = 0; i < savedPhrases.length(); i++) {
                    JSONObject item = savedPhrases.optJSONObject(i); if (item == null) continue;
                    String en = item.optString("en", "").trim(), es = item.optString("es", "").trim();
                    if (en.isEmpty() || es.isEmpty() || hasCustomPhrase(en, es)) continue;
                    phrases.add(new Phrase(normalizeCategory(item.optString("category", "Everyday")), item.optString("emoji", "💬"), en, es, true)); added++;
                }
                JSONArray saved = backup.optJSONArray("favorites");
                if (saved != null) for (int i = 0; i < saved.length(); i++) { String phrase = saved.optString(i, "").trim(); if (!phrase.isEmpty()) favorites.add(phrase); }
                saveCustom(); prefs.edit().putStringSet("favorites", new HashSet<>(favorites)).apply();
                activeCategory = "All"; buildScreen();
                Toast.makeText(this, language.equals("en") ? (added + " phrases restored. Existing phrases were kept.") : (added + " frases restauradas. Se conservaron las existentes."), Toast.LENGTH_LONG).show();
            }
        } catch (Exception error) {
            Toast.makeText(this, language.equals("en") ? "This file is not a valid Say It backup." : "Este archivo no es una copia válida de Say It.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean hasCustomPhrase(String en, String es) {
        for (Phrase phrase : phrases) if (phrase.custom && normalized(phrase.en).equals(normalized(en)) && normalized(phrase.es).equals(normalized(es))) return true;
        return false;
    }

    private void printCards() {
        PrintManager manager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        manager.print("Say It phrase cards", new CardsAdapter(printablePhrases()), new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setColorMode(PrintAttributes.COLOR_MODE_COLOR).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build());
    }
    private List<Phrase> printablePhrases() { List<Phrase> out = new ArrayList<>(); for (Phrase phrase : phrases) if (!phrase.translation(primaryPhraseLanguage).isEmpty()) out.add(phrase); return out; }
    private class CardsAdapter extends PrintDocumentAdapter {
        private final List<Phrase> printPhrases;
        private int pageCount;
        private PrintAttributes attributes;
        CardsAdapter(List<Phrase> printPhrases) { this.printPhrases = printPhrases; }
        @Override public void onLayout(android.print.PrintAttributes oldA, android.print.PrintAttributes newA, android.os.CancellationSignal cancel, LayoutResultCallback callback, android.os.Bundle extras) {
            if (cancel.isCanceled()) { callback.onLayoutCancelled(); return; }
            attributes = newA;
            pageCount = Math.max(1, (printPhrases.size() + 7) / 8);
            PrintDocumentInfo info = new PrintDocumentInfo.Builder("Say-It-cards.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(pageCount).build();
            callback.onLayoutFinished(info, true);
        }
        @Override public void onWrite(android.print.PageRange[] ranges, android.os.ParcelFileDescriptor dest, android.os.CancellationSignal cancel, WriteResultCallback callback) {
            PrintedPdfDocument pdf = new PrintedPdfDocument(MainActivity.this, attributes);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            List<android.print.PageRange> written = new ArrayList<>();
            for (int page = 0; page < pageCount; page++) {
                if (!includesPage(ranges, page)) continue;
                if (cancel.isCanceled()) { pdf.close(); callback.onWriteCancelled(); return; }
                PdfDocument.Page p = pdf.startPage(page); Canvas c = p.getCanvas();
                android.graphics.Rect content = p.getInfo().getContentRect();
                c.save(); c.translate(content.left, content.top); c.scale(content.width() / 595f, content.height() / 842f);
                c.drawColor(0xffffffff);
                paint.setColor(INK); paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); paint.setTextSize(26); c.drawText("say it", 25, 38, paint);
                paint.setTextSize(10); paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL)); paint.setColor(MUTED); c.drawText("COMMUNICATION CARDS  ·  ENGLISH + ESPAÑOL", 25, 55, paint);
                for (int k = 0; k < 8 && page * 8 + k < printPhrases.size(); k++) {
                    int col = k % 2, row = k / 2, left = 25 + col * 273, top = 73 + row * 184;
                    Phrase phrase = printPhrases.get(page * 8 + k);
                    paint.setStyle(Paint.Style.FILL); paint.setColor(tileColor(phrase.category)); c.drawRoundRect(left, top, left + 260, top + 170, 14, 14, paint);
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.2f); paint.setColor(0xffc8cec7); c.drawRoundRect(left, top, left + 260, top + 170, 14, 14, paint); paint.setStyle(Paint.Style.FILL);
                    drawPhraseIcon(c, phrase, left + 16, top + 14, 38, paint);
                    paint.setColor(INK); paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); paint.setTextSize(17); drawLines(c, phrase.translation(primaryPhraseLanguage), left + 16, top + 83, 25, paint, 29);
                    paint.setColor(MUTED); paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL)); paint.setTextSize(14); drawLines(c, secondaryPhraseLanguage.isEmpty() ? "" : phrase.translation(secondaryPhraseLanguage), left + 16, top + 133, 21, paint, 31);
                }
                c.restore(); pdf.finishPage(p); written.add(new android.print.PageRange(page, page));
            }
            try (android.os.ParcelFileDescriptor.AutoCloseOutputStream out = new android.os.ParcelFileDescriptor.AutoCloseOutputStream(dest)) { pdf.writeTo(out); }
            catch (Exception e) { pdf.close(); callback.onWriteFailed(e.getMessage()); return; }
            finally { pdf.close(); }
            callback.onWriteFinished(written.toArray(new android.print.PageRange[0]));
        }
    }
    private boolean includesPage(android.print.PageRange[] ranges, int page) { for (android.print.PageRange range : ranges) if (page >= range.getStart() && page <= range.getEnd()) return true; return false; }
    private void drawLines(Canvas c, String value, int x, int y, int lineHeight, Paint paint, int maxChars) { String[] words = value.split(" "); String line = ""; int n = 0; for (String word : words) { if ((line + " " + word).trim().length() > maxChars && !line.isEmpty()) { c.drawText(line, x, y + n++ * lineHeight, paint); line = word; } else line = (line + " " + word).trim(); } if (!line.isEmpty() && n < 2) c.drawText(line, x, y + n * lineHeight, paint); }

    private class PhraseIcon extends View {
        private Phrase phrase;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        PhraseIcon(Context context, Phrase phrase) { super(context); this.phrase = phrase; setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void setPhrase(Phrase phrase) { this.phrase = phrase; invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float side = Math.min(getWidth(), getHeight());
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xaaffffff);
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, side / 2f, paint);
            canvas.save(); canvas.translate((getWidth() - side) / 2f, (getHeight() - side) / 2f);
            drawPhraseIcon(canvas, phrase, 0, 0, side, paint); canvas.restore();
        }
    }

    private void drawPhraseIcon(Canvas canvas, Phrase phrase, float left, float top, float size, Paint paint) {
        canvas.save(); canvas.translate(left, top); canvas.scale(size / 36f, size / 36f);
        paint.setColor(phrase.category.equals("Needs") ? 0xffaa5745 : BLUE);
        paint.setStyle(Paint.Style.FILL); paint.setTypeface(materialSymbols); paint.setTextAlign(Paint.Align.CENTER);
        paint.setFontFeatureSettings("'liga' 1"); paint.setTextSize(30);
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = 18 - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText(materialSymbolFor(phrase), 18, baseline, paint);
        paint.setFontFeatureSettings(null); paint.setTextAlign(Paint.Align.LEFT); paint.setTypeface(Typeface.DEFAULT);
        canvas.restore();
    }
    private String materialSymbolFor(Phrase phrase) {
        String s = phrase.en.toLowerCase(Locale.ROOT);
        if (s.contains("help")) return "emergency";
        if (s.contains("drink")) return "water_drop";
        if (s.contains("hungry")) return "restaurant";
        if (s.contains("bathroom")) return "bathroom";
        if (s.contains("rest")) return "bed";
        if (s.contains("pain")) return "healing";
        if (s.equals("yes")) return "check_circle";
        if (s.equals("no")) return "block";
        if (s.contains("don't know")) return "help";
        if (s.contains("wait")) return "hourglass_top";
        if (s.contains("tired")) return "bedtime";
        if (s.contains("okay")) return "sentiment_satisfied";
        if (s.contains("talk")) return "chat_bubble";
        if (s.contains("listen")) return "hearing";
        if (s.contains("stay")) return "person";
        if (s.contains("love")) return "favorite";
        if (s.contains("thank")) return "volunteer_activism";
        if (s.contains("again")) return "replay";
        if (s.contains("home")) return "home";
        if (s.contains("stop")) return "stop_circle";
        if (s.contains("music")) return "headphones";
        if (s.contains("else")) return "more_horiz";
        return "chat_bubble";
    }

    private int tileColor(String category) { switch (category) { case "Needs": return 0xffffeee5; case "Food": return 0xfffff0df; case "Health": return 0xffe8edf7; case "Feelings": return 0xfffff3ce; case "People": return 0xffeee9f5; case "Choices": return 0xffe5f0eb; case "Activities": return 0xffe5f1f2; default: return 0xffe5f0eb; } }
    private String categoryLabel(String c) { if (language.equals("es")) { if (c.equals("All")) return "Todo"; if (c.equals("Needs")) return "Necesidades"; if (c.equals("Words")) return "Palabras"; if (c.equals("Food")) return "Comida"; if (c.equals("Health")) return "Salud"; if (c.equals("Feelings")) return "Sentimientos"; if (c.equals("People")) return "Personas"; if (c.equals("Choices")) return "Opciones"; if (c.equals("Activities")) return "Actividades"; if (c.equals("Everyday")) return "Cada día"; if (c.equals("Saved")) return "Guardadas"; } return c; }
    private String normalizeCategory(String s) { String n = normalized(s); if (n.contains("need") || n.contains("neces")) return "Needs"; if (n.contains("food") || n.contains("comida")) return "Food"; if (n.contains("health") || n.contains("salud")) return "Health"; if (n.contains("feel") || n.contains("sent")) return "Feelings"; if (n.contains("people") || n.contains("person")) return "People"; if (n.contains("choice") || n.contains("opcion")) return "Choices"; if (n.contains("activit") || n.contains("actividad")) return "Activities"; return "Everyday"; }
    private EditText edit(String hint) { EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint); e.setTextSize(accessibleTextSize(15)); e.setPadding(dp(12), 0, dp(12), 0); LinearLayout.LayoutParams p = params(-1, 52); p.bottomMargin = dp(10); e.setLayoutParams(p); return e; }
    private Button actionButton(String value, boolean primary) { Button b = new Button(this); b.setText(value); b.setTextSize(accessibleTextSize(13)); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD); b.setTextColor(primary ? 0xffffffff : BLUE); b.setBackground(roundRect(primary ? BLUE : 0xffe9ebf3, 15)); return b; }
    private TextView text(String value, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(value); t.setTextSize(accessibleTextSize(size)); t.setTextColor(color); if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); t.setIncludeFontPadding(true); return t; }
    private int accessibleTextSize(int size) { return largeText ? Math.round(size * 1.2f) : size; }
    private LinearLayout row() { return new SpacedRow(); }
    private LinearLayout column() { return new SpacedColumn(); }
    private class SpacedRow extends LinearLayout {
        SpacedRow() { super(MainActivity.this); setOrientation(LinearLayout.HORIZONTAL); }
        private ViewGroup.LayoutParams withRightGap(ViewGroup.LayoutParams original) {
            if (!(original instanceof LinearLayout.LayoutParams)) return original;
            LinearLayout.LayoutParams spaced = new LinearLayout.LayoutParams((LinearLayout.LayoutParams) original);
            if (spaced.rightMargin == 0) spaced.rightMargin = dp(6);
            return spaced;
        }
        @Override public void addView(View child, int index, ViewGroup.LayoutParams params) { super.addView(child, index, withRightGap(params)); }
    }
    private class SpacedColumn extends LinearLayout {
        SpacedColumn() { super(MainActivity.this); setOrientation(LinearLayout.VERTICAL); }
        private ViewGroup.LayoutParams withBottomGap(ViewGroup.LayoutParams original) {
            if (!(original instanceof LinearLayout.LayoutParams)) return original;
            LinearLayout.LayoutParams spaced = new LinearLayout.LayoutParams((LinearLayout.LayoutParams) original);
            if (spaced.bottomMargin == 0) spaced.bottomMargin = dp(8);
            return spaced;
        }
        @Override public void addView(View child, int index, ViewGroup.LayoutParams params) { super.addView(child, index, withBottomGap(params)); }
    }
    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
    private android.graphics.drawable.GradientDrawable roundRect(int color, int radius) { android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    @Override public void onBackPressed() { if (activeTab.equals("about")) { activeTab = "cards"; buildScreen(); } else super.onBackPressed(); }
    @Override protected void onDestroy() { if (tts != null) { tts.stop(); tts.shutdown(); } super.onDestroy(); }

    private String phraseId(String category, String english) { return normalized(category + "_" + english).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", ""); }

    private static class Phrase {
        final String id, category, emoji, en, es; final boolean custom;
        final java.util.Map<String, String> translations = new java.util.HashMap<>();
        Phrase(String category, String emoji, String en, String es, boolean custom) {
            this.category = category; this.emoji = emoji; this.en = en; this.es = es; this.custom = custom;
            this.id = (category + "_" + en).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
            translations.put("en", en); translations.put("es-MX", es);
        }
        String translation(String tag) { return translations.getOrDefault(tag, ""); }
    }
}








