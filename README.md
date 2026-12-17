# Create Aviate Fuel Compat

lets aviate engines run on other fuels without making octanated lava first

made for minecraft 1.21.1 neoforge and create aviate 0.1.0-beta  put the jar in mods with aviate on the client and server

| Aviate engine | Additional fuels |
| --- | --- |
| Inline, A-Bank, V-Bank, Boxer, Radial, Large Radial, Rotary | Gasoline, avgas, ethanol, and bioethanol (including Biofuel from Create Crafts & Additions) |
| Turboprop | Kerosene, jet fuel, diesel, and biodiesel |

fill it thru the usual fuel inlet or hose  octanated lava works too

same power and fuel use for each engine since aviate has those values fixed

works with fuels from petrochem tfmg diesel generators and crafts & additions

for modpacks you can add more fuids to `create_aviate_fuel_compat:piston_fuels` or `create_aviate_fuel_compat:turboprop_fuels` in a datapack

## Build

get jdk 21 and put `create_aviate-0.1.0-beta.jar` next to `build.gradle` then run `./gradlew build`  jar ends up in `build/libs/`

if the aviate jar is somewhere else use `-PaviateJar=/path/to/aviate.jar`
