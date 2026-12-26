package ru.givler.mbo.block.model;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.api.world.Waterlogging;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.integration.minefantasy2.MineFantasyTools;
import ru.givler.mbo.tileentity.ModelTileBase;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.manager.AnimationData;

public final class BlockOyster extends BlockDecorModel {
    // Bits 0..1 are the usual decor facing. Only empty shells left on the seabed can repopulate.
    private static final int BED = 8;
    private final boolean empty;

    public BlockOyster(boolean empty) {
        super(Material.clay, empty ? "mbo.oyster_shell" : "mbo.oyster", "oyster",
                empty ? "oyster_shell" : "oyster", false);
        this.empty = empty;
        if (empty) {
            withAnimatedHitboxes("oyster_opening","animation.oyster.open");
            withDisplayedItems(this::displayLoot);
        }
        setTickRandomly(empty);
        setHardness(.4F);
        setStepSound(soundTypeStone);
        applyModelHitboxes();
    }

    // Items are registered after blocks. Delay the display stacks until first use.
    private ItemStack meatSprite, pearlSprite, blackPearlSprite;

    private void displayLoot(ModelTileBase tile,float partial,ItemPlacement out) {
        if (!(tile instanceof Opening)) return;
        Opening shell=(Opening)tile;
        if (!shell.hasLoot()) return;
        float time=animationTime(shell,partial);
        float reveal=time<0 ? 1 : Math.min(1,Math.max(0,(time-1)/4));
        if (reveal==0) return;
        if (meatSprite==null) meatSprite=new ItemStack(MboItems.oysterMeat);
        if (pearlSprite==null) pearlSprite=new ItemStack(MboItems.pearl);
        if (shell.hasBlackPearl() && blackPearlSprite==null) blackPearlSprite=new ItemStack(MboItems.blackPearl);
        float bottom=2.25F/16+.002F;
        if (shell.hasMeat()) out.draw(meatSprite,shell.hasPearl()?-.105F:0,bottom+.066F*reveal,-.018F,-65,.50F,reveal);
        if (shell.hasPearl()) out.draw(shell.hasBlackPearl()?blackPearlSprite:pearlSprite,.145F,bottom+.053F*reveal,.075F,-65,.40F,reveal);
    }

    @Override public TileEntity createNewTileEntity(World w, int meta) {
        return empty && (meta & BED) != 0 ? new Opening() : super.createNewTileEntity(w,meta);
    }

    @Override public boolean canPlaceBlockAt(World w,int x,int y,int z) {
        return super.canPlaceBlockAt(w,x,y,z) && World.doesBlockHaveSolidTopSurface(w,x,y-1,z)
                && (empty || (w.getBlock(x,y,z).getMaterial()==Material.water && w.getBlockMetadata(x,y,z)==0));
    }

    @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor) {
        if (w.isRemote || World.doesBlockHaveSolidTopSurface(w,x,y-1,z)) return;
        boolean wet=Waterlogging.isWaterlogged(w,x,y,z);
        if (empty) dropBlockAsItem(w,x,y,z,new ItemStack(this));
        w.setBlock(x,y,z,wet ? Blocks.water : Blocks.air,0,3);
    }

    @Override public float getPlayerRelativeBlockHardness(EntityPlayer player,World w,int x,int y,int z) {
        float speed=super.getPlayerRelativeBlockHardness(player,w,x,y,z);
        // Bare hands should still work while swimming without Aqua Affinity.
        return speed>0 && player.getHeldItem()==null ? Math.max(speed,1F/8F) : speed;
    }

    @Override public int quantityDropped(Random random) { return empty ? 1 : 0; }
    @Override public int quantityDropped(int meta,int fortune,Random random) { return quantityDropped(random); }
    @Override public Item getItemDropped(int meta,Random random,int fortune) {
        return empty ? Item.getItemFromBlock(this) : null;
    }
    @Override protected boolean canSilkHarvest() { return false; }

    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer player,
                                               int side,float hitX,float hitY,float hitZ) {
        ItemStack held=player.getHeldItem();
        if (empty) {
            TileEntity raw=w.getTileEntity(x,y,z);
            if (!(raw instanceof Opening)) return false;
            Opening shell=(Opening)raw;
            if (!shell.hasLoot() || !player.canPlayerEdit(x,y,z,side,held)) return false;
            if (!w.isRemote && animationTime(shell,0)<0 && shell.collect(player)) {
                player.inventory.markDirty();
                // 1.7.10 suppresses slot packets while reconciling the held item after a use.
                if (player.inventoryContainer!=null) player.inventoryContainer.detectAndSendChanges();
                shell.markDirty();
                w.markBlockForUpdate(x,y,z);
                w.playSoundEffect(x+.5,y+.25,z+.5,"random.pop",.3F,1.15F);
            }
            return true;
        }
        if (!MineFantasyTools.canOpenOyster(held) || !player.canPlayerEdit(x,y,z,side,held)) return false;
        if (w.isRemote) return true;
        if (w.getBlock(x,y,z)!=this || !replace(w,x,y,z,MboBlocks.oysterShell,BED)) return false;
        TileEntity tile=w.getTileEntity(x,y,z);
        if (tile instanceof Opening) {
            ((Opening)tile).open(w.getTotalWorldTime(),w.rand);
            tile.markDirty();
            w.markBlockForUpdate(x,y,z);
        }
        w.playSoundEffect(x+.5,y+.25,z+.5,"mbo:block.oyster.crack",.55F,.82F+w.rand.nextFloat()*.12F);
        w.playSoundEffect(x+.5,y+.25,z+.5,"mbo:block.oyster.open",.32F,.84F);
        if (!player.capabilities.isCreativeMode) {
            held.damageItem(1,player);
            if (held.stackSize<=0) player.destroyCurrentEquippedItem();
        }
        return true;
    }

    private static boolean replace(World w,int x,int y,int z,Block block,int flags) {
        boolean wet=Waterlogging.isWaterlogged(w,x,y,z);
        if (!w.setBlock(x,y,z,block,(w.getBlockMetadata(x,y,z)&3)|flags,3)) return false;
        if (wet) Waterlogging.setWaterlogged(w,x,y,z,true);
        return true;
    }

    @Override public void breakBlock(World w,int x,int y,int z,Block block,int meta) {
        if (!w.isRemote && empty && (meta & BED)!=0) {
            TileEntity raw=w.getTileEntity(x,y,z);
            if (raw instanceof Opening) {
                Opening shell=(Opening)raw;
                int loot=shell.loot;
                shell.loot=0;
                if ((loot & Opening.MEAT)!=0) dropBlockAsItem(w,x,y,z,new ItemStack(MboItems.oysterMeat));
                if ((loot & Opening.PEARL)!=0) dropBlockAsItem(w,x,y,z,new ItemStack(MboItems.pearl));
                if ((loot & Opening.BLACK_PEARL)!=0) dropBlockAsItem(w,x,y,z,new ItemStack(MboItems.blackPearl));
            }
        }
        super.breakBlock(w,x,y,z,block,meta);
    }

    @Override public void updateTick(World w,int x,int y,int z,Random random) {
        if (w.isRemote || !empty || (w.getBlockMetadata(x,y,z)&BED)==0) return;
        TileEntity raw=w.getTileEntity(x,y,z);
        if (!(raw instanceof Opening) || ((Opening)raw).hasLoot() || random.nextInt(8)!=0
                || !Waterlogging.isWaterlogged(w,x,y,z) || w.getBlock(x,y+1,z)!=Blocks.water
                || !w.checkChunksExist(x-3,y-1,z-3,x+3,y+1,z+3)) return;
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
            if (dx*dx+dz*dz>9) continue;
            for (int dy=-1;dy<=1;dy++) {
                if (w.getBlock(x+dx,y+dy,z+dz)==MboBlocks.oyster) {
                    replace(w,x,y,z,MboBlocks.oyster,0);
                    return;
                }
            }
        }
    }

    @Override public float animationTime(ModelTileBase tile,float partial) {
        if (!(tile instanceof Opening)) return -1;
        Opening opening=(Opening)tile;
        if (tile.getWorldObj()==null) return -1;
        if (!opening.initialized && tile.getWorldObj().isRemote) return 0;
        if (opening.started<0) return -1;
        long age=Math.max(0,tile.getWorldObj().getTotalWorldTime()-opening.started);
        return age<motion(tile).ticks() ? age+partial : -1;
    }

    public static final class Opening extends ModelTileBase {
        private static final int MEAT=1, PEARL=2, BLACK_PEARL=4;
        private boolean initialized;
        private int loot;
        private long started=-1;

        void open(long now,Random random) {
            started=now;
            initialized=true;
            loot=MEAT;
            // One in fifty pearl-bearing oysters produces a black pearl instead.
            if (random.nextInt(12)==0) loot|=random.nextInt(50)==0 ? BLACK_PEARL : PEARL;
        }

        public boolean hasMeat() { return (loot & MEAT)!=0; }
        public boolean hasPearl() { return (loot & (PEARL|BLACK_PEARL))!=0; }
        public boolean hasBlackPearl() { return (loot & BLACK_PEARL)!=0; }
        public boolean hasLoot() { return loot!=0; }

        private boolean collect(EntityPlayer player) {
            int before=loot;
            if (hasMeat() && insert(player,MboItems.oysterMeat)) loot &= ~MEAT;
            if (hasPearl() && insert(player,hasBlackPearl()?MboItems.blackPearl:MboItems.pearl)) loot &= ~(PEARL|BLACK_PEARL);
            return before!=loot;
        }

        private static boolean insert(EntityPlayer player,Item item) {
            ItemStack stack=new ItemStack(item);
            // Creative inventories can report success while discarding an overflow stack.
            if (player.capabilities.isCreativeMode && player.inventory.getFirstEmptyStack()<0) {
                for (ItemStack slot:player.inventory.mainInventory) {
                    if (slot!=null && slot.isItemEqual(stack) && !slot.hasTagCompound()
                            && slot.stackSize<slot.getMaxStackSize())
                        return player.inventory.addItemStackToInventory(stack);
                }
                return false;
            }
            return player.inventory.addItemStackToInventory(stack);
        }

        public Opening() { super("oyster","oyster_opening","animation.oyster.open",false); }
        @Override public boolean canUpdate() { return false; }
        @Override public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setLong("OpenedAt",started);
            tag.setByte("OysterLoot",(byte)loot);
        }
        @Override public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            initialized=true;
            loot=tag.getByte("OysterLoot") & (MEAT|PEARL|BLACK_PEARL);
            started=tag.hasKey("OpenedAt") ? tag.getLong("OpenedAt") : -1;
        }
        @Override public void registerControllers(AnimationData data) {
            data.addAnimationController(new AnimationController<Opening>(this,"valve",0,event -> {
                String clip=((BlockOyster)getBlockType()).animationTime(this,0)>=0 ? "animation.oyster.open" : "animation.oyster.opened";
                event.getController().setAnimation(new AnimationBuilder().playAndHold(clip));
                return PlayState.CONTINUE;
            }));
        }
    }
}
