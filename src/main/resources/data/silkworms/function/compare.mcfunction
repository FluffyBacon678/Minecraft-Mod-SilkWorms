# Stand on level ground. Local coordinates keep Original on the left and Astra on the right.
execute rotated ~ 0 run summon silkworms:silk_moth ^1.2 ^1.25 ^3 {CustomName:{translate:'silkworms.compare.original',fallback:'Original'},NoAI:1b,NoGravity:1b,LifeTicks:72000,Tags:['silkworms_compare','silkworms_new_pair']}
execute rotated ~ 0 run summon silkworms:silk_moth ^-1.2 ^1.25 ^3 {CustomName:'Astra',NoAI:1b,NoGravity:1b,LifeTicks:72000,Tags:['silkworms_compare','silkworms_new_pair']}
execute as @e[type=silkworms:silk_moth,tag=silkworms_new_pair,distance=..5] positioned as @s run tp @s ~ ~ ~ ~180 0
tag @e[type=silkworms:silk_moth,tag=silkworms_new_pair,distance=..5] remove silkworms_new_pair
