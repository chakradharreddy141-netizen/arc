# Connect Arc

## Gmail

The Android OAuth registration belongs to the Google Cloud project owner. If the release fingerprint is already registered, install Arc and use Assistant → Connect Google. Grant read-only Gmail access to the academic account. No password or OAuth client secret belongs in Arc.

1. Choose a project and [enable Gmail API](https://console.cloud.google.com/apis/library/gmail.googleapis.com).
2. Configure [Google Auth Platform](https://console.cloud.google.com/auth/overview) branding and audience. For an external testing project add your academic address under Test users.
3. Under Data Access, add https://www.googleapis.com/auth/gmail.readonly. This is a restricted scope. Check campus policy and [Google verification requirements](https://developers.google.com/workspace/gmail/api/auth/scopes) before distributing a public integration.
4. [Create an Android OAuth client](https://developers.google.com/workspace/guides/create-credentials#android) with package in.arc.study and SHA-1 F4:BB:82:91:BF:C1:E1:C6:8B:8A:C0:9F:53:BA:EF:35:83:F4:1C:B6. A differently signed build requires a separate registration.
5. Sign in on a Google Play Services device. Compare a known inbox notice with its source. Check Sync now, then confirm a later background refresh. A campus administrator may need to allow the client.

## Gemini

Create a personal key in [Google AI Studio](https://aistudio.google.com/apikey) and restrict it to the Gemini API. Check provider data terms and quotas before sharing any academic material. In Arc, open Settings → Configure Gemini. Enter it only on your device. Saving a blank field removes the local credential. Revoke the key in AI Studio if compromised.

Start with a fictional pasted assignment. Ask Gemini for its deadline. Check the editable outgoing text and remove any sensitive details before pressing Send once. Gemini receives that text and a fixed instruction to treat sources as evidence. A follow-up includes the last exchange. No tool calls or settings changes are delegated to Gemini. A wrong model name, blocked network or missing quota can prevent a response. The model ID can be changed in Settings.

The Gmail permission and Gemini key are independent. You can use the local organizer with neither, Gmail with local summaries, or Gemini on pasted text without signing into Gmail.
