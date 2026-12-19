# Say It language packs

Language packs are small UTF-8 JSON files. They contain translations only; the app, icons, and phrase layout stay installed once. The Android app reads these files over HTTPS from this folder and stores selected packs on the device for offline use.

## Format

```json
{
  "tag": "fr-FR",
  "name": "Français · French",
  "reviewStatus": "draft",
  "translations": {
    "needs_i_need_help": "J’ai besoin d’aide"
  }
}
```

Keys use the category and English source phrase, lowercased and joined with underscores. Keep phrase keys stable when editing translations. Use BCP 47 language tags. New packs are drafts until a fluent speaker and an AAC user review them. Do not add machine-only wording as reviewed.

The first pack set covers Mandarin Chinese, Hindi, Arabic, French, Bengali, and Portuguese. Packs contain only starter phrases to keep downloads small. More phrases can be added over time.
