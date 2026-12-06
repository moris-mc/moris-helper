package org.NJ.hwamaihelper.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import java.util.List;
import java.util.UUID;

/** Optional Litematica/Printer integration. The server, never this client, moves items. */
public final class LitematicaRestock implements ClientModInitializer {
 private static final long TIMEOUT=3_000_000_000L, COOLDOWN=1_500_000_000L;
 private static boolean capable; private static UUID nonce; private static Pending pending; private static long cooldown; private static String dimension;
 public void onInitializeClient(){
  PayloadTypeRegistry.serverboundPlay().register(Packet.TYPE,Packet.CODEC); PayloadTypeRegistry.clientboundPlay().register(Response.TYPE,Response.CODEC); PayloadTypeRegistry.clientboundPlay().register(Capability.TYPE,Capability.CODEC);
  ClientPlayNetworking.registerGlobalReceiver(Capability.TYPE,(p,c)->c.client().execute(()->{if(p.nonce().equals(nonce))capable=p.supported()&&p.revision()>=1;}));
  ClientPlayNetworking.registerGlobalReceiver(Response.TYPE,(p,c)->c.client().execute(()->{if(pending!=null&&pending.id.equals(p.id())){pending=null;if(p.status()!=0)cooldown=System.nanoTime()+COOLDOWN;}}));
  ClientPlayConnectionEvents.JOIN.register((h,s,c)->{capable=false;pending=null;cooldown=0;nonce=UUID.randomUUID();if(ClientPlayNetworking.canSend(Packet.TYPE))ClientPlayNetworking.send(Packet.hello(nonce));});
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->clear());
  ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.level==null){dimension=null;return;}String d=c.level.dimension().identifier().toString();if(dimension!=null&&!dimension.equals(d)){pending=null;cooldown=0;}dimension=d;});
 }
 public static boolean requestMissing(List<ItemStack> choices,BlockPos target,String source){
  Minecraft mc=Minecraft.getInstance(); if(mc.player==null||mc.getConnection()==null||!capable||mc.player.hasInfiniteMaterials()||mc.gui.screen()!=null||mc.player.containerMenu!=mc.player.inventoryMenu||!mc.player.containerMenu.getCarried().isEmpty()||!ClientPlayNetworking.canSend(Packet.TYPE))return false;
  long now=System.nanoTime(); if(pending!=null){if(now-pending.sent>TIMEOUT){pending=null;cooldown=now+COOLDOWN;}else return true;} if(now<cooldown)return true;
  var inv=mc.player.getInventory(); for(ItemStack n:choices){if(n.isEmpty())continue;for(int i=0;i<36;i++)if(ItemStack.isSameItemSameComponents(inv.getItem(i),n))return false;if(ItemStack.isSameItemSameComponents(inv.getItem(40),n))return false;}
  for(ItemStack n:choices){if(n.isEmpty())continue;for(int i=0;i<36;i++){ItemStack box=inv.getItem(i);if(!(box.getItem() instanceof BlockItem b)||!(b.getBlock() instanceof ShulkerBoxBlock))continue;ItemContainerContents contents=box.get(DataComponents.CONTAINER);if(contents!=null&&contents.nonEmptyItemCopyStream().anyMatch(x->ItemStack.isSameItemSameComponents(x,n))){pending=new Pending(UUID.randomUUID(),now);String id=BuiltInRegistries.ITEM.getKey(n.getItem()).toString();ClientPlayNetworking.send(Packet.request(pending.id,target,mc.level.dimension().identifier().toString(),id,source));return true;}}}return false;
 }
 private static void clear(){capable=false;nonce=null;pending=null;cooldown=0;dimension=null;} private record Pending(UUID id,long sent){}
 public record Packet(int opcode,UUID id,UUID nonce,String dimension,int x,int y,int z,String item,String components,String source)implements CustomPacketPayload{
  public static final Type<Packet> TYPE=new Type<>(Identifier.fromNamespaceAndPath("moris","restock")); public static final StreamCodec<RegistryFriendlyByteBuf,Packet> CODEC=StreamCodec.of(Packet::write,Packet::read);
  static Packet hello(UUID n){return new Packet(0,null,n,"",0,0,0,"","{}","");} static Packet request(UUID id,BlockPos p,String d,String i,String s){return new Packet(1,id,null,d,p==null?-1:p.getX(),p==null?-1:p.getY(),p==null?-1:p.getZ(),i,"{}",s);}
  static void write(RegistryFriendlyByteBuf b,Packet p){b.writeVarInt(2);b.writeVarInt(p.opcode);if(p.opcode==0){b.writeUUID(p.nonce);return;}b.writeUUID(p.id);b.writeUtf(p.dimension,128);b.writeInt(p.x);b.writeInt(p.y);b.writeInt(p.z);b.writeUtf(p.item,128);b.writeUtf(p.components,4096);b.writeVarInt(-1);b.writeUtf(p.source,32);} static Packet read(RegistryFriendlyByteBuf b){if(b.readVarInt()!=2)throw new IllegalArgumentException("restock protocol");int o=b.readVarInt();if(o==0)return hello(b.readUUID());UUID id=b.readUUID();String d=b.readUtf(128);int x=b.readInt(),y=b.readInt(),z=b.readInt();String i=b.readUtf(128),c=b.readUtf(4096);b.readVarInt();return request(id,new BlockPos(x,y,z),d,i,b.readUtf(32));} public Type<Packet> type(){return TYPE;}
 }
 public record Response(UUID id,int status,int slot,int moved,String reason)implements CustomPacketPayload{public static final Type<Response> TYPE=new Type<>(Identifier.fromNamespaceAndPath("moris","restock_response"));public static final StreamCodec<RegistryFriendlyByteBuf,Response> CODEC=StreamCodec.of(Response::write,Response::read);static void write(RegistryFriendlyByteBuf b,Response p){b.writeVarInt(2);b.writeUUID(p.id);b.writeByte(p.status);b.writeVarInt(p.slot);b.writeVarInt(p.moved);b.writeUtf(p.reason,256);}static Response read(RegistryFriendlyByteBuf b){if(b.readVarInt()!=2)throw new IllegalArgumentException("restock response");return new Response(b.readUUID(),b.readByte(),b.readVarInt(),b.readVarInt(),b.readUtf(256));}public Type<Response> type(){return TYPE;}}
 public record Capability(UUID nonce,boolean supported,String name,int revision)implements CustomPacketPayload{public static final Type<Capability> TYPE=new Type<>(Identifier.fromNamespaceAndPath("moris","restock_capability"));public static final StreamCodec<RegistryFriendlyByteBuf,Capability> CODEC=StreamCodec.of(Capability::write,Capability::read);static void write(RegistryFriendlyByteBuf b,Capability p){b.writeVarInt(2);b.writeUUID(p.nonce);b.writeBoolean(p.supported);b.writeUtf(p.name,64);b.writeVarInt(p.revision);}static Capability read(RegistryFriendlyByteBuf b){if(b.readVarInt()!=2)throw new IllegalArgumentException("restock capability");return new Capability(b.readUUID(),b.readBoolean(),b.readUtf(64),b.readVarInt());}public Type<Capability> type(){return TYPE;}}
}
