## Create Aviate Fuel Compat

lets aviate engines run on other fuels & lubes without making octanated lava / castor oil the only fuel / lube available.

Addon is for minecraft 1.21.1, Deps are create aviate obv (currently "create_aviate-0.1.0-beta" taken from discord).


All aviate Engines can now use: 
Gasoline, avgas, ethanol, and bioethanol + biofuel (onto-lava can still be used)



- Compat works with fuels listed above, from addons like **create:petrochem** **create:the factory must grow** and **create:diesel generators** 
- tfmg lubrication oil and petrochem lubircant work in the oil sump same as castor oil
- horse urine from create estrogen works as coolant  put it in the coolant intake on a liquid cooled engine
- in the mods config, you can set a factor fr global fuel consumption, aswell as add / tweak your own valid liquids that go as fuel, lube or coolant.
  water powered engines are technically possible now, dont tell the cia

for now, the fuels have the same power/potency and fuel use for each engine since aviate has those values hardcoded for now. Maybe future update yk yk

for modpacks you can add more fuids to `create_aviate_fuel_compat:piston_fuels` in a datapack

## config stuffs

Open `config/create_aviate_fuel_compat-server.toml` after starting a world. neoforge has copy in the worlds `serverconfig` folder so you can have diff settings per world if you like.

consumption factors for oil and fuel both default to `1.0`. Set either to `0.0` to stop consuming that fluid. Set to `0.5` for half the consumption and so on...

In the config, you can tweak what engine types take what fuels. Types are `inline`, `a_bank`, `v_bank`, `boxer`, `radial`, `rotary`, `large_radial`.

Fuel / what fuel the respective engine gorup can consume is set here, while custom lube/oil and coolant entries are global. 
Again, potency is for later feature when I get to it, has no effect right now. 

Example:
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

