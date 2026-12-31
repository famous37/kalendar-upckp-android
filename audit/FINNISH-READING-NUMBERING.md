# Finnish Orthodox Scripture reference numbering and source errors

Reviewed only calendar reference labels and actual verse identity/edition boundaries, not copied modern Finnish translation text. Pinned source: author's `Bibliia-UPCKP-3.2.0.apk`, SHA-256 `0a9a2bad39c9f6eeb7029f4cb9fd5c07e2a02acb8b5dcc816e89bb7098587d6b`. Both-language row labels read directly from book JSONs, never executing APK code. See `finnish-numbering.json`: source reference → [Ukrainian edition reference, English edition reference]. These are **only for Finnish-source readings**, not a general renumbering of UOC-KP data. Each mapped range resolves completely in its proposed edition. Preserve the original Finnish source label in provenance; display the actual local labels. Preserve Finnish reading order in the disjoint Malachi passage.

| Source | Local change | Verified reason/source |
|---|---|---|
| Bar 3:36–4:4 | EN 3:35–4:4 | Finnish and UA start with confession of the one God, Brenton 3:35; stars in preceding verse consolidated in EN. [FI 2025 Christmas Eve](https://ort.fi/kirkkokalenteri/20251224/) |
| Ex 12:50–13:3,10–12,14–16,22:29 | UA final 22:30 | Finnish last verse concerns newborn livestock kept seven days and given on eighth; UA 22:30, EN 22:29. [FI Feb2](https://ort.fi/kirkkokalenteri/20270202/) |
| Ex 12:51–13:3,10–12,14–16,22:29 | UA final 22:30 | 2027 official printed guide p16 (physical p17) begins with 12:51 instead of website 12:50. The ultimate animal/days verse correspondence is unchanged. [FI 2027 liturgical guide](https://ort.fi/wp-content/uploads/2026/08/Liturgiset_ohjeet_2027.pdf) |
| Gen 32:1–10 | UA 31:55–32:9 | Finnish first verse Laban's farewell; last Jacob begins prayer to God of Abraham/Isaac. [Finnish Bible Gen32](https://www.raamattu.fi/raamattu/KR92/GEN.32) |
| Isa 8:13–9:7 | UA 8:13–9:8 | Source continues through God's word to Jacob/Israel; Finnish and Brenton 9:7, UA 9:8. [FI Feb22](https://ort.fi/kirkkokalenteri/20270222/) |
| Isa 9:5–6 | UA 9:6–7 | Child born and enduring government. [FI Christmas Eve 2025](https://ort.fi/kirkkokalenteri/20251224/) |
| Isa 9:6–7 | UA 9:7–8 | Finnish Royal Ninth Hour source actually gives enduring government, then word to Jacob. Keep its exact content, not the other Eve passage. [Ibid.](https://ort.fi/kirkkokalenteri/20251224/) |
| Isa 9:9–10:4 | UA 9:10–10:4 | Starts bricks fallen; Finnish/Brenton 9:9, UA 9:10. [FI Feb23](https://ort.fi/kirkkokalenteri/20270223/) |
| Isa 63:11–64:5 | UA 63:11–64:6 | End is filthy garment and withered leaves; Brenton/FI 64:5. [FI Holy Saturday 2026](https://ort.fi/kirkkokalenteri/20260404/) |
| Jer 31:31–34 | EN 38:31–34 | New Covenant (all four verses); Brenton 31:31–34 is against Moab, not valid content. [Ibid.](https://ort.fi/kirkkokalenteri/20260404/) |
| Joel 2:23–32 | EN 2:23–3:5 | Official FI Pentecost explicitly pairs 2:28–32 with 3:1–5. [FI Pentecost 2026](https://ort.fi/kirkkokalenteri/20260524/) |
| Joel 4:12–21 | UA 3:12–21 | Judgment in valley of Jehoshaphat; all ten verses correspond. [FI Feb3](https://ort.fi/kirkkokalenteri/20270203/) |
| Mal 3:1–2,5–7,12,17,4:4–6 | EN 3:1–2,5–7,12,17,24,22–23 | FI explicitly equates 4:4–6 with 3:22–24 in MT. Brenton has Elijah, turning hearts, and Moses **in different printed order**, so its actual labels for the reading order are 24,22,23 respectively. [FI Feb24](https://ort.fi/kirkkokalenteri/20270224/) |
| Mal 3:1–2,5–7,12,17–18,4:4–6; Mal 3:1–2,5–7,12,17–18,22–24 | UA 3:1–2,5–7,12,17–18,4:4–6; EN 3:1–2,5–7,12,17–18,24,22–23 | Same source/edition equivalence; printed 2027 Feb24 and May25 guide adds 3:18 and latter cites MT chapter 3:22–24. Preserve actual Moses→Elijah→hearts order. [2027 guide](https://ort.fi/wp-content/uploads/2026/08/Liturgiset_ohjeet_2027.pdf) |
| Mic 4:2,3,5,6:1–5,8,5:4 | UA final 5:5 | Official FI ends with peace and Assyria. [FI Apr29 2026](https://ort.fi/kirkkokalenteri/20260429/) |
| Mic 4:6–7,5:1–3 | UA 4:6–7,5:2–4 | Bethlehem, birth, shepherding. [FI Christmas Eve 2025](https://ort.fi/kirkkokalenteri/20251224/) |
| Mic 5:2–4 | UA 5:3–5 | Source actually begins birth/remnant and ends peace/Assyria. [Ibid.](https://ort.fi/kirkkokalenteri/20251224/) |
| Prov 13:20–14:6 | UA 13:21–14:6 | Source starts companionship of wise people, UA one verse higher due its additional 13:14; rest to end of ch13 advances by one. [FI Mar4](https://ort.fi/kirkkokalenteri/20270304/) |
| Wis 5:15–24,6:1–3 | EN 5:15–23,6:1–3 | Finnish body ends at 5:23, whose second part is UA 5:24; Brenton merges corresponding sentences in its 5:23. [FI Mar9 2026](https://ort.fi/kirkkokalenteri/20260309/) |

## Source errors, not edition differences

- **2026-03-09** malformed Lk 15:17–6:2, alternate Matins reference. Same feast 2027 names John 15:17–16:2 as the alternative, which is the martyr Gospel. Do not infer reversed Luke range. [2026](https://ort.fi/kirkkokalenteri/20260309/) / [2027](https://ort.fi/kirkkokalenteri/20270309/). Preserve source errors in audit.
- **2027-03-19** Prov 31:8–32 invalid (both editions and the page's own text end at 31). Correct Prov 31:8–31; source page also posts wrong Genesis prose under the correct Gen49:33–50:26 header (its posted prose is Gen46:33–47:26). Use correct appointment from header and source-independent Orthodox confirmation, not erroneous copied website body. [Finnish date](https://ort.fi/kirkkokalenteri/20270319/), [OCA corresponding Friday](https://www.oca.org/readings/daily/1989/04/21/3).
- **2027-03-27** printed guide Ex 13:20–14:32 invalid (chapter 14 ends 31). 2026 Finnish Holy Saturday official site gives Ex13:20–15:19. The 2027 printed guide names the Song of Moses separately, so preserve the corrected narrative Ex13:20–14:31 and separate Ex15:1–19 in its printed service position; these together cover the historical Finnish reading. [FI Holy Saturday 2026](https://ort.fi/kirkkokalenteri/20260404/).
- **2027-09-06** lead misnames Matthew 10:46–52; chapter 10 ends v42. Same date source reading header names Mark 10:46–52. Correct to Mark. [Finnish date](https://ort.fi/kirkkokalenteri/20270906/).
- **Daniel additions** source names Greek addition C:24–45, C:46–88a separately from Dan3:1–23. Both pinned Orthodox editions integrate C24–88 as Dan3:24–88 with matching anchors (song and first prayer, furnace, blessing three youths). Retain separate portions in liturgical order. The final verse suffix cannot be safely divided identically between editions; show original a and whole-verse context, not a fabricated partial or unmarked full verse.
- A/B verse suffixes, explicit alternatives and disjoint portions are not to be silently widened or merged. If exact word boundary cannot be verified in both editions, retain printed suffix in heading and explicitly identify whole-verse/chapter context, not exact pericope.
- Variant versions of book numbering and textual criticism remain distinct; e.g. Rom 16:25–27 doxology printed at 14:24–26 in both pinned editions, existing audit already supports. Existing YLT comparisons for source label gaps may continue as separately identified, never silently substitute.

## Edition segmentation without exact numerical equivalence

- Gen 7:11–8:3 / Gen 8:4–21 at Finnish Feb25/26 split at ark resting; EN Brenton 8:3 combines diminishing waters + ark rest, and 8:4–5 cover portions of Finnish/UA 8:5. A one-to-one number mapping cannot preserve the boundary without splitting a source verse. Use exact source context and distinguish local translation numbering; no automatic map. [Feb25](https://ort.fi/kirkkokalenteri/20270225/) / [Feb26](https://ort.fi/kirkkokalenteri/20270226/).
- Dan 3:46–88 (source final 88a) has no EN Brenton 67–70. Independent [Brenton text](https://ebible.org/eng-Brenton/DAG03.htm) also jumps 66→71. Preserve source-range caption with contextual text and missing labels, do not fabricate.

- 1Kgs 7:51,8:1,3–7,9–11: UA 7:51 has completion and David's dedicated gifts. EN Brenton 7:50 finishes Solomon's own house; 8:1 combines completion of both houses after twenty years and assembly for the ark; gifts absent. No valid exact 7:51 replacement. Keep source citations/context and note absent label; no silent 7:50 or collapsing whole range.
