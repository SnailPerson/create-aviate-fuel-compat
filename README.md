## Create Aviate Fuel Compat

lets aviate engines run on other fuels & lubes without making octanated lava / castor oil the only fuel / lube available.

Addon is for minecraft 1.21.1, Deps are create aviate obv (currently "create_aviate-0.1.0-beta" taken from discord).


piston engines start with octanated lava, gasoline, ethanol and create additions bioethanol



- Compat works with fuels listed above, from addons like **create:petrochem** **create:the factory must grow** and **create:diesel generators** 
- tfmg lubrication oil and petrochem lubircant work in the oil sump same as castor oil
- horse urine from create estrogen works as coolant  put it in the coolant intake on a liquid cooled engine
- in the mods config, you can set a factor fr global fuel consumption, aswell as add / tweak your own valid liquids that go as fuel, lube or coolant.
  water powered engines are technically possible now, dont tell the cia

for now, the fuels have the same power/potency and fuel use for each engine since aviate has those values hardcoded for now. Maybe future update yk yk

## config stuffs

Open `config/create_aviate_fuel_compat-server.toml` after starting a world. neoforge has copy in the worlds `serverconfig` folder so you can have diff settings per world if you like.

consumption factors for oil and fuel both default to `1.0`. Set either to `0.0` to stop consuming that fluid. Set to `0.5` for half the consumption and so on...

In the config, you can tweak what engine types take what fuels. Types are `inline`, `a_bank`, `v_bank`, `boxer`, `radial`, `rotary`, `large_radial`.

the defaults show up in the config now. delete `"create_aviate:octanated_lava"` in `[fuels.v_bank]` and the v banks stop taking it. if you want an empty fuel list leave the section header there. oils and coolants are global and work the same way. old configs get the defaults filled in once and keep any custom fluids and consumption settings.

use the source fluid id, that covers the flowing version too. for modpacks you can use a quoted `#tag` to allow every fluid in that tag. if you already use the datapack tag, add `"#create_aviate_fuel_compat:piston_fuels" = 1.0` to whichever engine families should use it.

potency is for later, has no effect right now.

Example:
```toml
[consumption]
fuel = 0.8
oil = 1.0

[fuels.v_bank]
"create_aviate:octanated_lava" = 1.0
"createdieselgenerators:gasoline" = 1.0
"tfmg:gasoline" = 1.0
"petrochem:gasoline" = 1.0
"createdieselgenerators:ethanol" = 1.0
"createaddition:bioethanol" = 1.0
"tfmg:creosote" = 0.7

[oils]
additional = ["create_aviate:castor_oil", "tfmg:lubrication_oil", "petrochem:lubricant", "createaddition:seed_oil"]

[coolants.additional]
"minecraft:water" = 1.0
"create_aviate:antifreeze" = 1.0
"create_aviate:profreeze" = 1.0
"estrogen:horse_urine" = 1.0
"estrogen:filtrated_horse_urine" = 1.0
```

