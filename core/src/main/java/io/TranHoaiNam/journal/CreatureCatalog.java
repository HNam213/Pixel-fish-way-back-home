package io.TranHoaiNam.journal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Danh mục theo tài nguyên thực tế. Tên tham chiếu không khẳng định sprite là loài chính xác. */
public final class CreatureCatalog {
    public static final class Entry {
        public final String id,name,group,maps,scientific,classification,habitat,range,nature,game;
        Entry(String id,String name,String group,String maps,String scientific,String classification,String habitat,String range,String nature,String game){
            this.id=id;this.name=name;this.group=group;this.maps=maps;this.scientific=scientific;this.classification=classification;this.habitat=habitat;this.range=range;this.nature=nature;this.game=game;
        }
    }
    private static final List<Entry> entries = new ArrayList<Entry>();
    static {
        entries.add(new Entry("blue_fish","Blue Fish","REEF","1-4","Fictional player character","Game species","Shallow reefs and coastal waters (game).","Not assigned.","A blue and yellow fish created for Way Back Home.","Dash to escape or catch prey. Grows by eating smaller fish."));
        entries.add(new Entry("firefish","Firefish","REEF","5-7","Inspired by Nemateleotris magnifica","Gobiidae (reference species)","Tropical reef slopes and sheltered crevices.","Indo-Pacific (reference species).","The reference fire goby is a small dartfish with an elongated first dorsal fin.","Hold right click to draw nearby smaller prey inward."));
        entries.add(new Entry("coastal_chromis","Coastal Chromis","REEF","1-4","Chromis sp. (unconfirmed)","Pomacentridae","Coastal reefs and open water near coral.","Species not established.","Chromis often form schools and feed on small planktonic prey.","Small schooling prey; worth 3 points in standard maps."));
        entries.add(new Entry("goldstripe_snapper","Goldstripe Snapper","REEF","1-4","Lutjanus sp. (unconfirmed)","Lutjanidae","Coastal reefs and sandy areas.","Species not established.","Snappers are generally carnivorous and feed on fish and crustaceans.","Small schooling prey; worth 4 points in standard maps."));
        entries.add(new Entry("sergeant_major","Sergeant Major","REEF","1-4","Abudefduf sp. (unconfirmed)","Pomacentridae","Shallow rocky and coral reefs.","Species not established.","Striped damselfish often aggregate; males of some species guard eggs.","Medium fish; worth 14 points in standard maps."));
        entries.add(new Entry("spotted_reef_grouper","Spotted Reef Grouper","PREDATORS","1-4","Epinephelinae (unconfirmed species)","Serranidae group","Reef ledges and rocky shelters.","Species not established.","Groupers are usually ambush predators with a large mouth.","Large predator; worth 32 points in standard maps when edible."));
        entries.add(new Entry("reef_barracuda","Reef Barracuda","PREDATORS","1-4, 7","Sphyraena sp. (unconfirmed)","Sphyraenidae","Coastal waters near reefs.","Species not established.","Barracudas have streamlined bodies and hunt other fish.","Oversized predator; avoid its mouth. Map 7 also has rushing hunters."));
        entries.add(new Entry("trimma_goby","Trimma Goby","REEF","5","Trimma sp. (unconfirmed)","Gobiidae","Reef crevices and coral surfaces.","Species not established.","Tiny reef gobies often shelter in small spaces.","Small prey; 3 points."));
        entries.add(new Entry("blue_green_chromis","Blue-green Chromis","REEF","5-6","Chromis viridis (reference)","Pomacentridae","Tropical coral reefs.","Indo-Pacific.","A schooling damselfish that shelters among coral branches.","Small schooling prey; 4 points."));
        entries.add(new Entry("clownfish","Clownfish","REEF","5-6","Amphiprion sp. (unconfirmed)","Pomacentridae","Reefs with host sea anemones.","Indo-Pacific group.","Clownfish live in close association with anemones; the group has a social hierarchy.","Medium fish; 14 points."));
        entries.add(new Entry("sixline_wrasse","Sixline Wrasse","REEF","5-6","Pseudocheilinus hexataenia (reference)","Labridae","Coral-rich reef slopes.","Indo-Pacific.","A small striped wrasse that seeks shelter in coral branches.","Fast medium fish; 16 points."));
        entries.add(new Entry("red_lionfish","Red Lionfish","PREDATORS","5-6","Pterois volitans (reference)","Scorpaenidae","Marine reefs and rocky areas.","Indo-Pacific native range; introduced elsewhere.","Lionfish have elaborate fins and venomous spines; they prey on small animals.","Large predator; 32 points when edible."));
        entries.add(new Entry("coral_grouper","Coral Grouper","PREDATORS","5-6","Grouper (species unconfirmed)","Serranidae group","Coral and rocky reefs.","Species not established.","Groupers commonly use reef structure to conceal themselves while hunting.","Oversized predator; cannot be eaten in these maps."));
        entries.add(new Entry("cardinalfish","Cardinalfish","REEF","6-7","Apogonidae (unconfirmed species)","Apogonidae","Reef crevices and sheltered areas.","Species not established.","Many cardinalfish shelter by day and feed on small prey at night.","Small schooling prey; 4 points."));
        entries.add(new Entry("anthias","Anthias","REEF","6-7","Anthiine fish (unconfirmed species)","Anthiine group","Coral reefs and reef slopes.","Species not established.","Many anthias swim in groups above reefs and feed on zooplankton.","Small schooling prey; 5 points."));
        entries.add(new Entry("royal_gramma","Royal Gramma","REEF","6-7","Gramma loreto (reference)","Grammatidae","Reef caves and ledges.","Western Atlantic / Caribbean.","A small reef fish with contrasting purple and yellow coloration.","Medium fish; 15 points in Map 6, 12 in Map 7."));
        entries.add(new Entry("squirrelfish","Squirrelfish","PREDATORS","6-7","Holocentridae (unconfirmed species)","Holocentridae","Reef caves and ledges.","Species not established.","Large eyes are characteristic of many nocturnal squirrelfish.","Large fish; 34 points in Map 6, 24 in Map 7."));
        entries.add(new Entry("golden_fish","Golden Reef Fish","RARE","1-4","Fictional rare variant","Game species","Coastal reefs (game).","Not assigned.","The golden coloration and rarity are gameplay features, not a scientific identification.","Very fast rare prey; bonus points vary by map."));
        entries.add(new Entry("golden_shrimp","Golden Shrimp","RARE","5","Fictional golden variant","Crustacean-inspired","Reef shelters (game).","Not assigned.","Real shrimp are crustaceans with jointed appendages; the golden variant is fictional.","Rare prey; grants 45 points."));
        entries.add(new Entry("golden_seahorse","Golden Seahorse","RARE","6-7","Fictional golden variant","Hippocampus-inspired","Reefs and sheltered waters (game).","Not assigned.","Real seahorses have prehensile tails; males brood developing young.","Rare prey; 65 points, plus 10 seconds in Map 7."));
        entries.add(new Entry("moray_eel","Moray Eel","PREDATORS","5","Muraenidae (unconfirmed species)","Muraenidae","Rocky reef crevices and caves.","Species not established.","Morays have elongated bodies and often shelter in holes while hunting.","Ambush predator that lunges out of caves."));
        entries.add(new Entry("lizardfish","Lizardfish","PREDATORS","6","Synodontidae (unconfirmed species)","Synodontidae","Sandy bottoms and reefs.","Species not established.","Many lizardfish wait near the bottom before lunging at prey.","Emerges from coral cover to ambush the player."));
        entries.add(new Entry("moon_jelly","Moon Jelly","OTHER","4","Aurelia sp. (unconfirmed)","Scyphozoa","Coastal marine waters.","Species not established.","Moon jellies have a translucent bell and capture small drifting prey.","White jellyfish; contact temporarily stuns the player."));
        entries.add(new Entry("glow_jelly","Glowing Jellyfish","OTHER","6-7","Unidentified jellyfish","Cnidaria-inspired","Reefs and tunnels (game).","Not assigned.","Jellyfish propel themselves by contracting their bell; this glowing sprite is stylized.","Contact stuns in Map 6; decorative in Map 7."));
        entries.add(new Entry("anemone","Sea Anemone","OTHER","5","Actiniaria (unconfirmed species)","Anthozoa","Attached to reef surfaces.","Species not established.","Sea anemones have tentacles with stinging cells and may host symbiotic animals.","Reef environment creature."));
        entries.add(new Entry("butterfly","Butterfly","OTHER","2","Lepidoptera (unconfirmed species)","Insecta","Terrestrial habitats above water.","Species not established.","Butterflies have scaled wings; many adults feed on nectar.","Surface prey: jump out of the water to catch it."));
        entries.add(new Entry("dragonfly","Dragonfly","OTHER","2","Odonata (unconfirmed species)","Insecta","Freshwater-associated terrestrial habitats.","Species not established.","Dragonflies are aerial insect predators; their young develop in water.","Surface prey: jump out of the water to catch it."));
        entries.add(new Entry("kraken","Kraken","LEGENDARY","7","Legendary creature","Fictional","Endless Tunnel (game).","Not applicable.","A legendary many-armed sea monster. This version is part of the game's fictional world.","Pursues the player through the tunnel; keep moving."));
    }
    public static List<Entry> all(){return Collections.unmodifiableList(entries);}
    public static Entry get(String id){for(Entry e:entries)if(e.id.equals(id))return e;return null;}
    private CreatureCatalog(){}
}
