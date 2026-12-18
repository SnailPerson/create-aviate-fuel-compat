## Create Aviate Fuel Compat

lets aviate engines run on other fuels without making octanated lava the only fuel available.

Addon is for minecraft 1.21.1, Deps are create aviate (currently "create_aviate-0.1.0-beta" taken from discord).


All aviate Engines can now use: 
Gasoline, avgas, ethanol, and bioethanol + biofuel (onto-lava can still be used)




for now, the fuels have the same power/potency and fuel use for each engine since aviate has those values hardcoded for now. Maybe future update yk yk

Compat works with fuels listed above, from addons like **create:petrochem** **create:the factory must grow** and **create:diesel generators** 

tfmg lubrication oil and petrochem lubircant work in the oil sump same as castor oil

horse urine from create estrogen works as coolant  put it in the coolant intake on a liquid cooled engine

for modpacks you can add more fuids to `create_aviate_fuel_compat:piston_fuels` in a datapack

## Server config

Open `config/create_aviate_fuel_compat-server.toml` after starting a world. NeoForge also supports a copy in the world's `serverconfig` folder for per-world settings.

Both consumption multipliers default to `1.0`. Set either to `0.0` to stop consuming that fluid. The multipliers also apply to the turboprop.

Add fluid IDs to the generated sections. The fuel sections are `inline`, `a_bank`, `v_bank`, `boxer`, `radial`, `rotary`, and `large_radial`. The built-in fluids are accepted automatically. Oil and coolant additions apply across engines that use those fluids. Fuel and coolant potency values are stored for later and currently have no gameplay effect.

```toml
[consumption]
fuel = 0.8
oil = 1.0

[fuels]
v_bank = { "tfmg:creosote" = 0.7 }

[oils]
additional = ["createaddition:seed_oil"]

[coolants]
additional = { "tfmg:cooling_fluid" = 0.7 }
```

