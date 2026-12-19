# Respawn Recap

### An Outer Wilds-inspired client-side respawn animation for Minecraft.

Requires [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) on Fabric. NeoForge bundles a private, relocated Kotlin runtime to preserve Minecraft 1.20.5 support; Kotlin for Forge is not required.

![Respawn Recap](media/respawn-recap-demo.gif)

Screenshots are saved periodically as you play the game. Then, upon death, the mod replays your memories in an Outer Wilds-inspired Nomai memory-download animation.

Screenshots are cleared each time the replay happens and are thinned out to a default limit of 300, set by `max_screenshot_count` in `config/respawnrecap.properties`. The storage location can be found at `.minecraft/respawnrecap/replay/<worldname_worldid>`. It also contains a backup of the last recording you saw if you would like to review it after you've watched it. I would recommend deleting these recordings if you find you need space on your computer.


<sub>This work is unofficial Fan Content created under permission from the [Mobius Digital Fan Content Policy](https://www.mobiusdigitalgames.com/fan-content-policy.html). It includes creative elements which are the property of Mobius Digital and it is neither approved nor endorsed by Mobius Digital.</sub>
