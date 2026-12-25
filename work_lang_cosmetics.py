import json, sys, os, collections
EN = {
 "astralclient.mode.eclipse": "Eclipse", "astralclient.mode.comet_trail": "Comet Trail", "astralclient.mode.royal_crest": "Royal Crest",
 "astralclient.mode.ember": "Ember", "astralclient.mode.glacier": "Glacier", "astralclient.mode.sakura_night": "Sakura Night",
 "astralclient.mode.circuit": "Circuit", "astralclient.mode.astral_monogram": "Astral Monogram",
 "astralclient.mode.comet_trail_animated": "Comet Trail (Animated)", "astralclient.mode.ember_animated": "Ember (Animated)",
 "astralclient.mode.bandana_paisley": "Paisley Bandana", "astralclient.mode.bandana_onyx": "Onyx Bandana",
 "astralclient.mode.bandana_bluecamo": "Blue Camo Bandana", "astralclient.mode.bandana_tricolore": "Tricolore Bandana",
 "astralclient.mode.snapback_nightfall": "Nightfall Snapback", "astralclient.mode.snapback_sandstone": "Sandstone Snapback",
 "astralclient.mode.backpack_trailblazer": "Trailblazer Backpack", "astralclient.mode.backpack_nebula": "Nebula Backpack",
 "astralclient.mode.necklace_star": "Star Necklace", "astralclient.mode.mini_me": "Mini-Me",
 "astralclient.mode.aura_stardust": "Stardust Aura", "astralclient.mode.aura_ember": "Ember Aura",
 "astralclient.cosmetics.head": "Head", "astralclient.cosmetics.body": "Body", "astralclient.cosmetics.pet": "Pet", "astralclient.cosmetics.aura": "Aura",
 "astralclient.cosmetics.animated": "Animated", "astralclient.cosmetics.new": "New",
 "astralclient.cosmetics.headNote": "Headwear follows your head (sneaking and emotes too) and hides under helmets, skulls and pumpkins.",
 "astralclient.cosmetics.bodyNote": "Backpacks hide while you wear an elytra and push your cape back; the necklace hides under a chestplate.",
 "astralclient.cosmetics.petNote": "Mini-Me sits on your left shoulder wearing your own skin. Hidden in first person and while gliding.",
 "astralclient.cosmetics.auraNote": "Client-side particles around your feet, rate-limited. Not shown in first person unless you turn it on.",
 "astralclient.cosmetics.petOff": "No pet",
 "astralclient.setting.auraFirstPerson": "Show own aura in first person",
 "astralclient.setting.hat": "Headwear", "astralclient.setting.body": "Bodywear", "astralclient.setting.pet": "Pet", "astralclient.setting.aura": "Aura",
 "astralclient.cosmetics.note": "Other Astral players see your cosmetics too (synced online). Purely visual: no gameplay advantage.",
 "astralclient.emotes.hint": "Hold %s, point and release • click • keys 1-9, 0",
 "astralclient.emote.facepalm": "Facepalm", "astralclient.emote.victory": "Victory", "astralclient.emote.salute": "Salute",
 "astralclient.emote.shrug": "Shrug", "astralclient.emote.think": "Think", "astralclient.emote.cheer": "Cheer",
}
IT = {
 "astralclient.mode.eclipse": "Eclissi", "astralclient.mode.comet_trail": "Scia di Cometa", "astralclient.mode.royal_crest": "Stemma Reale",
 "astralclient.mode.ember": "Brace", "astralclient.mode.glacier": "Ghiacciaio", "astralclient.mode.sakura_night": "Notte di Sakura",
 "astralclient.mode.circuit": "Circuito", "astralclient.mode.astral_monogram": "Monogramma Astral",
 "astralclient.mode.comet_trail_animated": "Scia di Cometa (Animata)", "astralclient.mode.ember_animated": "Brace (Animata)",
 "astralclient.mode.bandana_paisley": "Bandana Paisley", "astralclient.mode.bandana_onyx": "Bandana Onice",
 "astralclient.mode.bandana_bluecamo": "Bandana Mimetica Blu", "astralclient.mode.bandana_tricolore": "Bandana Tricolore",
 "astralclient.mode.snapback_nightfall": "Snapback Nightfall", "astralclient.mode.snapback_sandstone": "Snapback Sabbia",
 "astralclient.mode.backpack_trailblazer": "Zaino Trailblazer", "astralclient.mode.backpack_nebula": "Zaino Nebula",
 "astralclient.mode.necklace_star": "Collana Stella", "astralclient.mode.mini_me": "Mini-Me",
 "astralclient.mode.aura_stardust": "Aura Polvere di Stelle", "astralclient.mode.aura_ember": "Aura di Brace",
 "astralclient.cosmetics.head": "Testa", "astralclient.cosmetics.body": "Corpo", "astralclient.cosmetics.pet": "Pet", "astralclient.cosmetics.aura": "Aura",
 "astralclient.cosmetics.animated": "Animato", "astralclient.cosmetics.new": "Nuovo",
 "astralclient.cosmetics.headNote": "I copricapi seguono la testa (anche da accovacciato e nelle emote) e si nascondono sotto elmi, teste e zucche.",
 "astralclient.cosmetics.bodyNote": "Gli zaini si nascondono con l'elytra e spostano indietro il mantello; la collana si nasconde sotto la corazza.",
 "astralclient.cosmetics.petNote": "Mini-Me siede sulla tua spalla sinistra con la tua skin. Nascosto in prima persona e durante il volo con l'elytra.",
 "astralclient.cosmetics.auraNote": "Particelle lato client intorno ai piedi, a frequenza limitata. In prima persona non si vedono, salvo se lo attivi.",
 "astralclient.cosmetics.petOff": "Nessun pet",
 "astralclient.setting.auraFirstPerson": "Mostra la tua aura in prima persona",
 "astralclient.setting.hat": "Copricapo", "astralclient.setting.body": "Accessorio corpo", "astralclient.setting.pet": "Pet", "astralclient.setting.aura": "Aura",
 "astralclient.cosmetics.note": "Anche gli altri giocatori Astral vedono i tuoi cosmetici (sincronizzati online). Solo estetici: nessun vantaggio di gioco.",
 "astralclient.emotes.hint": "Tieni %s, punta e rilascia • clic • tasti 1-9, 0",
 "astralclient.emote.facepalm": "Facepalm", "astralclient.emote.victory": "Vittoria", "astralclient.emote.salute": "Saluto Militare",
 "astralclient.emote.shrug": "Boh", "astralclient.emote.think": "Pensieroso", "astralclient.emote.cheer": "Tifo",
}
for root in sys.argv[1:]:
    d = os.path.join(root, 'src/main/resources/assets/astralclient/lang')
    for fn, add in (('en_us.json', EN), ('it_it.json', IT)):
        p = os.path.join(d, fn)
        data = json.load(open(p, encoding='utf-8'), object_pairs_hook=collections.OrderedDict)
        data.update(add)
        json.dump(data, open(p, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
        open(p, 'a', encoding='utf-8').write('\n')
        print(p, len(data))
