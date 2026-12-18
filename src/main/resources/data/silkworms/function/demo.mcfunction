# In-place animation demo. The moth stays at viewing height and expires after two minutes.
execute rotated ~ 0 run summon silkworms:silk_moth ^ ^1.25 ^3 {CustomName:'Astra Demo',NoAI:1b,NoGravity:1b,LifeTicks:2400,Tags:['silkworms_compare','silkworms_new_demo']}
execute as @e[type=silkworms:silk_moth,tag=silkworms_new_demo,distance=..5] positioned as @s run tp @s ~ ~ ~ ~180 0
tag @e[type=silkworms:silk_moth,tag=silkworms_new_demo,distance=..5] remove silkworms_new_demo
