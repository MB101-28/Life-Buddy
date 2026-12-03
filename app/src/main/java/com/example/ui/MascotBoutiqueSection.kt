package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MascotAccessory
import com.example.model.MascotConfig
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotMood
import com.example.model.MascotOutfit
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.StarEarnReason
import com.example.model.accessoryStarPrice
import com.example.model.habitatStarPrice
import com.example.ui.theme.LocalWellnessPalette

enum class BoutiqueCategory(val label: String) {
    ALL("All Gear ✨"),
    OUTFITS("Outfits & Capes 🦸"),
    PET_PALS("Tiny Pet Pals 🐾"),
    ROOM_EFFECTS("Room Effects ✨"),
    ACCESSORIES("Hats & Shades 🧢"),
    ROOM_DECOR("Cozy Room 🛋️"),
    HABITATS("Habitats 🌿")
}

private sealed class BoutiqueCatalogEntry(
    val key: String,
    val category: BoutiqueCategory,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val costStars: Int,
    val isOwned: Boolean,
    val isEquipped: Boolean
) {
    class Outfit(
        val value: MascotOutfit,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "out_${value.name}",
        category = BoutiqueCategory.OUTFITS,
        emoji = value.emoji,
        title = value.title,
        subtitle = value.tagline,
        costStars = value.starCost,
        isOwned = owned,
        isEquipped = equipped
    )

    class PetPal(
        val value: MascotPetPal,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "pet_${value.name}",
        category = BoutiqueCategory.PET_PALS,
        emoji = value.emoji,
        title = value.title,
        subtitle = value.tagline,
        costStars = value.starCost,
        isOwned = owned,
        isEquipped = equipped
    )

    class RoomEffect(
        val value: MascotRoomEffect,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "fx_${value.name}",
        category = BoutiqueCategory.ROOM_EFFECTS,
        emoji = value.emoji,
        title = value.title,
        subtitle = value.tagline,
        costStars = value.starCost,
        isOwned = owned,
        isEquipped = equipped
    )

    class Accessory(
        val value: MascotAccessory,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "acc_${value.name}",
        category = BoutiqueCategory.ACCESSORIES,
        emoji = value.emoji,
        title = value.title,
        subtitle = "Cute wearable gear for ${value.title.lowercase()}",
        costStars = accessoryStarPrice(value),
        isOwned = owned,
        isEquipped = equipped
    )

    class Decor(
        val value: MascotRoomDecor,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "dec_${value.name}",
        category = BoutiqueCategory.ROOM_DECOR,
        emoji = value.emoji,
        title = value.title,
        subtitle = "Cozy item placed inside your mascot's room",
        costStars = value.starCost,
        isOwned = owned,
        isEquipped = equipped
    )

    class Habitat(
        val value: MascotHabitat,
        owned: Boolean,
        equipped: Boolean
    ) : BoutiqueCatalogEntry(
        key = "hab_${value.name}",
        category = BoutiqueCategory.HABITATS,
        emoji = value.emoji,
        title = value.title,
        subtitle = "Full scenic backdrop for ${value.title.lowercase()}",
        costStars = habitatStarPrice(value),
        isOwned = owned,
        isEquipped = equipped
    )
}

@Composable
fun MascotBoutiqueContent(
    mascot: MascotConfig,
    mood: MascotMood,
    starBalance: Int,
    inventory: MascotInventory,
    onBuyOrEquipAccessory: (MascotAccessory) -> Unit,
    onBuyOrEquipOutfit: (MascotOutfit) -> Unit,
    onBuyOrEquipPetPal: (MascotPetPal) -> Unit,
    onBuyOrEquipRoomEffect: (MascotRoomEffect) -> Unit,
    onBuyOrEquipDecor: (MascotRoomDecor) -> Unit,
    onBuyOrEquipHabitat: (MascotHabitat) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var selectedCategory by remember { mutableStateOf(BoutiqueCategory.ALL) }
    var tryOnItem by remember(mascot) { mutableStateOf<BoutiqueCatalogEntry?>(null) }

    val allEntries = remember(mascot, inventory) {
        buildList {
            MascotOutfit.entries.forEach {
                add(BoutiqueCatalogEntry.Outfit(it, inventory.ownsOutfit(it), mascot.outfit == it))
            }
            MascotPetPal.entries.forEach {
                add(BoutiqueCatalogEntry.PetPal(it, inventory.ownsPetPal(it), mascot.petPal == it))
            }
            MascotRoomEffect.entries.forEach {
                add(BoutiqueCatalogEntry.RoomEffect(it, inventory.ownsRoomEffect(it), mascot.roomEffect == it))
            }
            MascotAccessory.entries.forEach {
                add(BoutiqueCatalogEntry.Accessory(it, inventory.ownsAccessory(it), mascot.accessory == it))
            }
            MascotRoomDecor.entries.forEach {
                add(BoutiqueCatalogEntry.Decor(it, inventory.ownsDecor(it), mascot.roomDecor == it))
            }
            MascotHabitat.entries.forEach {
                add(BoutiqueCatalogEntry.Habitat(it, inventory.ownsHabitat(it), mascot.habitat == it))
            }
        }
    }

    val filteredEntries = remember(allEntries, selectedCategory) {
        if (selectedCategory == BoutiqueCategory.ALL) {
            allEntries.filter { it.costStars > 0 || it.isEquipped }
        } else {
            allEntries.filter { it.category == selectedCategory }
        }
    }

    val previewConfig = remember(mascot, tryOnItem) {
        val base = mascot.copy(useCustomImage = false)
        when (val item = tryOnItem) {
            null -> mascot
            is BoutiqueCatalogEntry.Outfit -> base.copy(outfit = item.value)
            is BoutiqueCatalogEntry.PetPal -> base.copy(petPal = item.value)
            is BoutiqueCatalogEntry.RoomEffect -> base.copy(roomEffect = item.value)
            is BoutiqueCatalogEntry.Accessory -> base.copy(accessory = item.value)
            is BoutiqueCatalogEntry.Decor -> base.copy(roomDecor = item.value)
            is BoutiqueCatalogEntry.Habitat -> base.copy(habitat = item.value)
        }
    }

    fun activateEntry(entry: BoutiqueCatalogEntry) {
        tryOnItem = null
        when (entry) {
            is BoutiqueCatalogEntry.Outfit -> onBuyOrEquipOutfit(entry.value)
            is BoutiqueCatalogEntry.PetPal -> onBuyOrEquipPetPal(entry.value)
            is BoutiqueCatalogEntry.RoomEffect -> onBuyOrEquipRoomEffect(entry.value)
            is BoutiqueCatalogEntry.Accessory -> onBuyOrEquipAccessory(entry.value)
            is BoutiqueCatalogEntry.Decor -> onBuyOrEquipDecor(entry.value)
            is BoutiqueCatalogEntry.Habitat -> onBuyOrEquipHabitat(entry.value)
        }
    }

    val unlockedCount = remember(inventory) {
        inventory.unlockedOutfits.size +
            inventory.unlockedPetPals.size +
            inventory.unlockedRoomEffects.size +
            inventory.unlockedAccessories.size +
            inventory.unlockedDecor.size +
            inventory.unlockedHabitats.size
    }

    LazyColumn(
        modifier = modifier.testTag("mascot_boutique_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boutique_stage_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${mascot.name}'s Star Boutique 🛍️",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Spend Buddy Stars on outfits, pet pals & cozy room magic!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.sunSoft,
                            modifier = Modifier.testTag("boutique_star_balance_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Buddy Stars",
                                    tint = palette.sunAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$starBalance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MascotPortraitView(
                            config = previewConfig,
                            mood = mood,
                            modifier = Modifier.size(152.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (tryOnItem != null) "Live Try-On Preview 👀" else "Equipped Look ✨",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            LoadoutBadgeLine("🦸", previewConfig.outfit.title)
                            LoadoutBadgeLine("🐾", previewConfig.petPal.title)
                            LoadoutBadgeLine("✨", previewConfig.roomEffect.title)
                            LoadoutBadgeLine("🧢", previewConfig.accessory.title)
                            Text(
                                text = "Collection: $unlockedCount unlocked 🎉",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    tryOnItem?.let { previewing ->
                        val canBuyPreview = previewing.isOwned || starBalance >= previewing.costStars
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Trying On: ${previewing.emoji} ${previewing.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { activateEntry(previewing) },
                                        enabled = canBuyPreview,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("boutique_tryon_buy_button")
                                    ) {
                                        Text(
                                            when {
                                                previewing.isEquipped -> "Equipped ✓"
                                                previewing.isOwned -> "Equip Free ✨"
                                                canBuyPreview -> "Buy ${previewing.costStars} ⭐"
                                                else -> "Need ${previewing.costStars - starBalance} ⭐"
                                            },
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { tryOnItem = null },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("boutique_tryon_reset_button")
                                    ) {
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(BoutiqueCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("boutique_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        items(filteredEntries.chunked(2), key = { row -> row.joinToString("_") { it.key } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { entry ->
                    BoutiqueItemCard(
                        entry = entry,
                        starBalance = starBalance,
                        isTryingOn = tryOnItem?.key == entry.key,
                        onTryOn = { tryOnItem = if (tryOnItem?.key == entry.key) null else entry },
                        onAction = { activateEntry(entry) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Earn More Buddy Stars 🌟",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StarEarnReason.entries) { reason ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = "${reason.emoji} ${reason.label} (+${reason.stars}⭐)",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadoutBadgeLine(icon: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(icon, style = MaterialTheme.typography.labelMedium)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BoutiqueItemCard(
    entry: BoutiqueCatalogEntry,
    starBalance: Int,
    isTryingOn: Boolean,
    onTryOn: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val canAfford = entry.isOwned || starBalance >= entry.costStars

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                entry.isEquipped -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                isTryingOn -> palette.waterSoft
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        border = when {
            entry.isEquipped -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isTryingOn -> BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        },
        modifier = modifier.testTag("boutique_card_${entry.key}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.creamSurface,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(entry.emoji, style = MaterialTheme.typography.headlineSmall)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        entry.isEquipped -> MaterialTheme.colorScheme.primary
                        entry.isOwned -> MaterialTheme.colorScheme.secondaryContainer
                        canAfford -> palette.sunSoft
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = when {
                            entry.isEquipped -> "Active ✓"
                            entry.isOwned -> "Owned"
                            else -> "${entry.costStars} ⭐"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (entry.isEquipped) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!entry.isEquipped) {
                    OutlinedButton(
                        onClick = onTryOn,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("boutique_try_${entry.key}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Try on ${entry.title}",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (entry.isEquipped) {
                    FilledTonalButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("boutique_buy_${entry.key}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wearing", maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onAction,
                        enabled = canAfford,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("boutique_buy_${entry.key}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                entry.isOwned -> "Equip"
                                canAfford -> "Buy"
                                else -> "Need ${entry.costStars - starBalance}⭐"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
