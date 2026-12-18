package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.Tiers;
import com.stellarharvest.registry.ModBlocks;
import com.stellarharvest.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider {
    private ModLanguageProvider() {}

    public static class English extends LanguageProvider {
        public English(PackOutput output) {
            super(output, StellarHarvest.MOD_ID, "en_us");
        }

        @Override
        protected void addTranslations() {
            add("itemGroup.stellarharvest", "Stellar Harvest");
            add(ModBlocks.ORBITAL_LAUNCHER.get(), "Orbital Launcher");
            add(ModBlocks.ORBITAL_RECEIVER.get(), "Orbital Receiver");
            add(ModBlocks.FLEET_TERMINAL.get(), "Fleet Terminal");
            add(ModItems.TARGETING_CORE.get(), "Targeting Core");
            add(ModItems.THRUSTER.get(), "Thruster");
            add(ModItems.TARGETING_BEACON.get(), "Targeting Beacon");
            for (int t = 1; t <= Tiers.MAX; t++) add(ModItems.drone(t), "Mining Drone (Tier " + t + ")");

            add("tooltip.stellarharvest.tier", "Tier %s");
            add("tooltip.stellarharvest.drone.mines", "Full power on asteroids up to tier %s; much weaker above");
            add("tooltip.stellarharvest.drone.hint", "Launch it with an Orbital Launcher. Stays in orbit forever.");
            add("tooltip.stellarharvest.beacon.target", "Target: %s");
            add("tooltip.stellarharvest.beacon.no_target", "No target");
            add("tooltip.stellarharvest.beacon.hint", "Scan it in a Targeting Array: finds one more asteroid of this resource.");
            add("info.stellarharvest.launch_cost", "Launch cost: %s FE");
            add("info.stellarharvest.drone.power", "Mining power: %s on tier %s asteroids (less on lower tiers)");
            add("info.stellarharvest.drone.reference", "%s of them on a tier 1 asteroid: %s");
            add("info.stellarharvest.drone.table", "Production of %s of these drones:");
            add("info.stellarharvest.drone.table_row", "  tier %s asteroid: %s");
            add("info.stellarharvest.drone.scaling", "Doubling a fleet multiplies its production by %s.");
            add("info.stellarharvest.beacon.tier", "Resource tier %s: best mined by tier %s drones or better");
            add("info.stellarharvest.beacon.energy", "Receiver energy: %s FE per item");
            add("info.stellarharvest.beacon.table", "Production of one full Standard asteroid (%s robots):");
            add("info.stellarharvest.beacon.table_row", "  tier %s drones: %s");
            add("info.stellarharvest.launcher", "Launches mining drones into orbit (adds them to your fleet). Charges with FE: higher tier drones cost more. Removing the item refunds the charge. Accepts automation.");
            add("info.stellarharvest.receiver", "Receives everything your fleet mines. Needs FE for each item received, and pushes items into adjacent inventories (or let pipes extract them). Only one receiver per player is active: sneak + use to activate another. Items waiting are kept in orbit, breaking the receiver loses nothing.");
            add("info.stellarharvest.terminal", "Shows your fleet: unlocked asteroids, drones per tier and production. Assign each drone tier to each asteroid individually.");
            add("info.stellarharvest.core", "Crafting component of targeting beacons: combine it with 4 storage blocks of the resource to target.");

            add("gui.stellarharvest.energy", "Energy: %s / %s FE");
            add("gui.stellarharvest.launcher.idle", "Insert a mining drone");
            add("gui.stellarharvest.array.idle", "Insert a targeting beacon to scan for an asteroid");
            add("block.stellarharvest.targeting_array", "Targeting Array");
            add("info.stellarharvest.array", "Scans targeting beacons, 3 at a time. A scan takes a few seconds (longer for higher tiers) and draws its FE cost as it goes; without energy it pauses. Each beacon finds one asteroid of a random class (Fragment, Standard, Rich, Motherlode, Legendary) that sets how many drones it holds and how rich it is. Removing a beacon refunds the energy. Accepts automation.");
            add("info.stellarharvest.install_cost", "Install cost: %s FE");
            add("info.stellarharvest.beacon.capacity", "Finds one asteroid: %s to %s drones, random class");
            add("gui.stellarharvest.terminal.tooltip.capacity", "Robots: %s / %s (%s asteroids)");
            add("gui.stellarharvest.launcher.charging", "Charging... %s%%");
            add("gui.stellarharvest.launcher.already_unlocked", "Asteroid already unlocked");
            add("gui.stellarharvest.launcher.invalid_target", "Unknown asteroid");
            add("gui.stellarharvest.launcher.no_owner", "No owner: break and replace");
            add("gui.stellarharvest.terminal.title", "Fleet Terminal");
            add("gui.stellarharvest.terminal.owner", "Owner: %s");
            add("gui.stellarharvest.terminal.receiver_ok", "Receiver online");
            add("gui.stellarharvest.terminal.receiver_missing", "No receiver!");
            add("gui.stellarharvest.terminal.empty",
                    "No asteroid unlocked yet. Craft a Targeting Beacon with 4 storage blocks of a resource and install it in a Targeting Array.");
            add("gui.stellarharvest.terminal.total", "Total: %s");
            add("gui.stellarharvest.terminal.hint", "Shift ±10 · Ctrl ±100 · Right-click: all/none");
            add("gui.stellarharvest.terminal.tier_info", "Tier %s robots: %s (%s free)");
            add("gui.stellarharvest.terminal.auto", "Auto");
            add("gui.stellarharvest.terminal.clear", "Clear");
            add("gui.stellarharvest.terminal.tooltip.undertier", "Drones below tier %s mine here at a heavy penalty");
            add("gui.stellarharvest.terminal.tooltip.resource_tier", "Resource tier %s");
            add("gui.stellarharvest.terminal.tooltip.robots", "Tier %s robots: %s");
            add("gui.stellarharvest.terminal.tooltip.no_robots", "No robot assigned");
            add("gui.stellarharvest.terminal.tooltip.power", "Mining power: %s");
            add("gui.stellarharvest.terminal.tooltip.rate", "Production: %s");

            add("message.stellarharvest.receiver.active", "Active receiver of %s");
            add("message.stellarharvest.receiver.inactive", "Inactive receiver (owner: %s). Sneak + use to activate it.");
            add("message.stellarharvest.receiver.activated", "This receiver is now active");
            add("message.stellarharvest.receiver.energy", "Energy: %s / %s FE");
            add("message.stellarharvest.receiver.buffer", "Buffered items: %s");
            add("message.stellarharvest.receiver.rate", "Production: %s");

            add("jade.stellarharvest.owner", "Owner: %s");
            add("jade.stellarharvest.launching", "Launching %s: %s%%");
            add("jade.stellarharvest.charge", "%s / %s FE");
            add("jade.stellarharvest.receiver.active", "Active receiver");
            add("jade.stellarharvest.receiver.inactive", "Inactive receiver (sneak + use to activate)");
            add("jade.stellarharvest.receiver.rate", "Production: %s");
            add("jade.stellarharvest.receiver.buffer", "Buffered: %s items");
            add("config.jade.plugin_stellarharvest.owner", "Stellar Harvest: owner");
            add("config.jade.plugin_stellarharvest.launcher", "Stellar Harvest: launch progress");
            add("config.jade.plugin_stellarharvest.receiver", "Stellar Harvest: receiver");
            add("info.stellarharvest.beacon.scan_time", "Scan time: %s s");
            add("info.stellarharvest.beacon.classes", "Asteroid classes (chance, drones, richness):");
            add("info.stellarharvest.beacon.class_row", "  %s: %s%%, %s drones, x%s");
            add("info.stellarharvest.beacon.first", "The first asteroid of a resource is never a Fragment.");
            add("asteroid_class.stellarharvest.fragment", "Fragment");
            add("asteroid_class.stellarharvest.standard", "Standard");
            add("asteroid_class.stellarharvest.rich", "Rich");
            add("asteroid_class.stellarharvest.motherlode", "Motherlode");
            add("asteroid_class.stellarharvest.legendary", "Legendary");
            add("gui.stellarharvest.array.channel", "Channel %s");
            add("gui.stellarharvest.array.scanning", "Scanning %s: %s%%");
            add("gui.stellarharvest.array.no_energy", "No energy");
            add("gui.stellarharvest.array.signal", "Signal");
            add("gui.stellarharvest.array.found_title", "%s #%s");
            add("gui.stellarharvest.array.stats", "%s drones · x%s");
            add("gui.stellarharvest.array.last", "Last found: %s %s");
            add("gui.stellarharvest.array.tooltip.capacity", "Holds %s drones");
            add("gui.stellarharvest.array.tooltip.richness", "Richness: x%s");
            add("gui.stellarharvest.terminal.tooltip.expand", "Click the name to show the asteroids");
            add("message.stellarharvest.scan.found", "Scan complete: %s asteroid found! %s #%s (%s drones, x%s)");
            add("message.stellarharvest.scan.legendary", "%s found a %s %s asteroid!");
            add("jade.stellarharvest.scanning", "Scanning %s: %s%%");
            add("config.jade.plugin_stellarharvest.array", "Stellar Harvest: targeting array scans");
        }
    }

    public static class French extends LanguageProvider {
        public French(PackOutput output) {
            super(output, StellarHarvest.MOD_ID, "fr_fr");
        }

        @Override
        protected void addTranslations() {
            add("itemGroup.stellarharvest", "Stellar Harvest");
            add(ModBlocks.ORBITAL_LAUNCHER.get(), "Lanceur orbital");
            add(ModBlocks.ORBITAL_RECEIVER.get(), "Receveur orbital");
            add(ModBlocks.FLEET_TERMINAL.get(), "Terminal de flotte");
            add(ModItems.TARGETING_CORE.get(), "Noyau de ciblage");
            add(ModItems.THRUSTER.get(), "Propulseur");
            add(ModItems.TARGETING_BEACON.get(), "Balise de ciblage");
            for (int t = 1; t <= Tiers.MAX; t++) add(ModItems.drone(t), "Drone de minage (tier " + t + ")");

            add("tooltip.stellarharvest.tier", "Tier %s");
            add("tooltip.stellarharvest.drone.mines", "Pleine puissance jusqu'aux astéroïdes de tier %s ; bien plus faible au-delà");
            add("tooltip.stellarharvest.drone.hint", "À lancer avec un lanceur orbital. Reste en orbite pour toujours.");
            add("tooltip.stellarharvest.beacon.target", "Cible : %s");
            add("tooltip.stellarharvest.beacon.no_target", "Aucune cible");
            add("tooltip.stellarharvest.beacon.hint", "Scannez-la dans une baie de ciblage : trouve un astéroïde de plus de cette ressource.");
            add("info.stellarharvest.launch_cost", "Coût de lancement : %s FE");
            add("info.stellarharvest.drone.power", "Puissance de minage : %s sur les astéroïdes de tier %s (moins sur les tiers inférieurs)");
            add("info.stellarharvest.drone.reference", "%s de ces drones sur un astéroïde de tier 1 : %s");
            add("info.stellarharvest.drone.table", "Production de %s de ces drones :");
            add("info.stellarharvest.drone.table_row", "  astéroïde de tier %s : %s");
            add("info.stellarharvest.drone.scaling", "Doubler une flotte multiplie sa production par %s.");
            add("info.stellarharvest.beacon.tier", "Ressource de tier %s : idéalement des drones de tier %s ou plus");
            add("info.stellarharvest.beacon.energy", "Énergie du receveur : %s FE par item");
            add("info.stellarharvest.beacon.table", "Production d'un astéroïde Standard plein (%s robots) :");
            add("info.stellarharvest.beacon.table_row", "  drones de tier %s : %s");
            add("info.stellarharvest.launcher", "Lance les drones de minage en orbite (ajoutés à votre flotte). Se charge en FE : les drones de tier élevé coûtent plus cher. Retirer l'objet rend l'énergie. Compatible automatisation.");
            add("info.stellarharvest.receiver", "Reçoit tout ce que votre flotte extrait. Consomme des FE par item reçu et pousse les items dans les inventaires adjacents (ou laissez des tuyaux les extraire). Un seul receveur actif par joueur : accroupi + clic pour en activer un autre. Les items en attente restent en orbite : casser le receveur ne fait rien perdre.");
            add("info.stellarharvest.terminal", "Affiche votre flotte : astéroïdes débloqués, drones par tier et production. Affectez chaque tier de drones à chaque astéroïde individuellement.");
            add("info.stellarharvest.core", "Composant des balises de ciblage : à combiner avec 4 blocs de stockage de la ressource visée.");

            add("gui.stellarharvest.energy", "Énergie : %s / %s FE");
            add("gui.stellarharvest.launcher.idle", "Insérez un drone de minage");
            add("gui.stellarharvest.array.idle", "Insérez une balise de ciblage pour chercher un astéroïde");
            add("block.stellarharvest.targeting_array", "Baie de ciblage");
            add("info.stellarharvest.array", "Scanne les balises de ciblage, 3 à la fois. Un scan dure quelques secondes (plus pour les tiers élevés) et consomme son coût en FE au fil du scan ; sans énergie il se met en pause. Chaque balise trouve un astéroïde de classe aléatoire (Fragment, Standard, Riche, Filon-mère, Légendaire) qui fixe le nombre de drones qu'il accueille et sa richesse. Retirer une balise rend l'énergie. Compatible automatisation.");
            add("info.stellarharvest.install_cost", "Coût d'installation : %s FE");
            add("info.stellarharvest.beacon.capacity", "Trouve un astéroïde : %s à %s drones, classe aléatoire");
            add("gui.stellarharvest.terminal.tooltip.capacity", "Robots : %s / %s (%s astéroïdes)");
            add("gui.stellarharvest.launcher.charging", "Chargement... %s %%");
            add("gui.stellarharvest.launcher.already_unlocked", "Astéroïde déjà débloqué");
            add("gui.stellarharvest.launcher.invalid_target", "Astéroïde inconnu");
            add("gui.stellarharvest.launcher.no_owner", "Sans propriétaire : cassez et reposez");
            add("gui.stellarharvest.terminal.title", "Terminal de flotte");
            add("gui.stellarharvest.terminal.owner", "Propriétaire : %s");
            add("gui.stellarharvest.terminal.receiver_ok", "Receveur actif");
            add("gui.stellarharvest.terminal.receiver_missing", "Aucun receveur !");
            add("gui.stellarharvest.terminal.empty",
                    "Aucun astéroïde débloqué. Fabriquez une balise de ciblage avec 4 blocs d'une ressource et installez-la dans une baie de ciblage.");
            add("gui.stellarharvest.terminal.total", "Total : %s");
            add("gui.stellarharvest.terminal.hint", "Maj ±10 · Ctrl ±100 · Clic droit : tout/rien");
            add("gui.stellarharvest.terminal.tier_info", "Robots tier %s : %s (%s libres)");
            add("gui.stellarharvest.terminal.auto", "Auto");
            add("gui.stellarharvest.terminal.clear", "Vider");
            add("gui.stellarharvest.terminal.tooltip.undertier", "Les drones de tier inférieur à %s minent ici avec un fort malus");
            add("gui.stellarharvest.terminal.tooltip.resource_tier", "Ressource de tier %s");
            add("gui.stellarharvest.terminal.tooltip.robots", "Robots tier %s : %s");
            add("gui.stellarharvest.terminal.tooltip.no_robots", "Aucun robot affecté");
            add("gui.stellarharvest.terminal.tooltip.power", "Puissance de minage : %s");
            add("gui.stellarharvest.terminal.tooltip.rate", "Production : %s");

            add("message.stellarharvest.receiver.active", "Receveur actif de %s");
            add("message.stellarharvest.receiver.inactive", "Receveur inactif (propriétaire : %s). Accroupi + clic pour l'activer.");
            add("message.stellarharvest.receiver.activated", "Ce receveur est maintenant actif");
            add("message.stellarharvest.receiver.energy", "Énergie : %s / %s FE");
            add("message.stellarharvest.receiver.buffer", "Items en tampon : %s");
            add("message.stellarharvest.receiver.rate", "Production : %s");

            add("jade.stellarharvest.owner", "Propriétaire : %s");
            add("jade.stellarharvest.launching", "Lancement de %s : %s %%");
            add("jade.stellarharvest.charge", "%s / %s FE");
            add("jade.stellarharvest.receiver.active", "Receveur actif");
            add("jade.stellarharvest.receiver.inactive", "Receveur inactif (accroupi + clic pour l'activer)");
            add("jade.stellarharvest.receiver.rate", "Production : %s");
            add("jade.stellarharvest.receiver.buffer", "En tampon : %s items");
            add("config.jade.plugin_stellarharvest.owner", "Stellar Harvest : propriétaire");
            add("config.jade.plugin_stellarharvest.launcher", "Stellar Harvest : progression du lancement");
            add("config.jade.plugin_stellarharvest.receiver", "Stellar Harvest : receveur");
            add("info.stellarharvest.beacon.scan_time", "Durée du scan : %s s");
            add("info.stellarharvest.beacon.classes", "Classes d'astéroïdes (chance, drones, richesse) :");
            add("info.stellarharvest.beacon.class_row", "  %s : %s %%, %s drones, x%s");
            add("info.stellarharvest.beacon.first", "Le premier astéroïde d'une ressource n'est jamais un Fragment.");
            add("asteroid_class.stellarharvest.fragment", "Fragment");
            add("asteroid_class.stellarharvest.standard", "Standard");
            add("asteroid_class.stellarharvest.rich", "Riche");
            add("asteroid_class.stellarharvest.motherlode", "Filon-mère");
            add("asteroid_class.stellarharvest.legendary", "Légendaire");
            add("gui.stellarharvest.array.channel", "Canal %s");
            add("gui.stellarharvest.array.scanning", "Scan de %s : %s %%");
            add("gui.stellarharvest.array.no_energy", "Pas d'énergie");
            add("gui.stellarharvest.array.signal", "Signal");
            add("gui.stellarharvest.array.found_title", "%s #%s");
            add("gui.stellarharvest.array.stats", "%s drones · x%s");
            add("gui.stellarharvest.array.last", "Dernier trouvé : %s %s");
            add("gui.stellarharvest.array.tooltip.capacity", "Accueille %s drones");
            add("gui.stellarharvest.array.tooltip.richness", "Richesse : x%s");
            add("gui.stellarharvest.terminal.tooltip.expand", "Cliquez sur le nom pour voir les astéroïdes");
            add("message.stellarharvest.scan.found", "Scan terminé : astéroïde %s trouvé ! %s #%s (%s drones, x%s)");
            add("message.stellarharvest.scan.legendary", "%s a trouvé un astéroïde %s de %s !");
            add("jade.stellarharvest.scanning", "Scan de %s : %s %%");
            add("config.jade.plugin_stellarharvest.array", "Stellar Harvest : scans de la baie de ciblage");
        }
    }
}
