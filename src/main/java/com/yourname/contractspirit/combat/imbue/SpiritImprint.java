package com.yourname.contractspirit.combat.imbue;

public enum SpiritImprint {
   WEN_QI("wen_qi", 1, 0, "warm_jade_dew", 1),
   HONG_SHENG("hong_sheng", 1, 2, "warm_jade_dew", 2),
   CHU_SHOU("chu_shou", 1, 1, "tear_crystal", 1),
   XIAN_HUAN("xian_huan", 3, 0, "ring_bronze", 1),
   PAN_SHI("pan_shi", 3, 1, "ring_bronze", 2),
   TONG_PAO("tong_pao", 3, 1, "fellowship_wood", 1),
   ZHE_LIU("zhe_liu", 0, 1, "memory_jade", 1),
   YAN_SHU("yan_shu", 0, 1, "memory_jade", 2),
   JIU_XIA("jiu_xia", 0, 2, "memory_jade", 3),
   CHAN_SUO("chan_suo", 2, 2, "binding_rope", 1),
   CAN_JIN("can_jin", 2, 1, "binding_rope", 1),
   GU_ZHI("gu_zhi", 2, 2, "corroded_iron", 1),
   PING_XI("ping_xi", 5, 1, "frost_essence", 1),
   HAN_MANG("han_mang", 5, 1, "frost_essence", 2),
   ZHE_CANG("zhe_cang", 5, 1, "frost_essence", 1),
   LIE_BO("lie_bo", 4, 2, "grudge_sand", 1),
   SHI_ZHU("shi_zhu", 4, 2, "corroded_iron", 2),
   GU_FENG("gu_feng", 4, 2, "grudge_sand", 2),
   XIAN_HUA("xian_hua", 6, 0, "bell_petal", 1),
   MING_LING("ming_ling", 6, 1, "bell_petal", 2),
   YE_CAN("ye_can", 6, 0, "bell_petal", 1),
   SHUANG_QI("shuang_qi", -1, 1, "twin_pact_shard", 1),
   TAO_TIE("tao_tie", -1, 1, "harvest_ear", 1),
   DIAN_WEN("dian_wen", -1, 2, "frenzy_shard", 1),
   HUI_SUI("hui_sui", -1, 2, "radiance_marrow", 1);

   private final String id;
   private final int emotion;
   private final int tier;
   private final String material;
   private final int materialCount;

   private SpiritImprint(String id, int emotion, int tier, String material, int materialCount) {
      this.id = id;
      this.emotion = emotion;
      this.tier = tier;
      this.material = material;
      this.materialCount = materialCount;
   }

   public String id() {
      return this.id;
   }

   public int emotion() {
      return this.emotion;
   }

   public int tier() {
      return this.tier;
   }

   public boolean isSpecial() {
      return this.emotion < 0;
   }

   public String materialId() {
      return "contract_spirit:" + this.material;
   }

   public int materialCount() {
      return this.materialCount;
   }

   public String nameKey() {
      return "tooltip.contract_spirit.imprint." + this.id;
   }

   public String descKey() {
      return "tooltip.contract_spirit.imprint." + this.id + ".desc";
   }

   public SpiritImprint opposite() {
      SpiritImprint var10000;
      switch (this) {
         case HONG_SHENG -> var10000 = LIE_BO;
         case LIE_BO -> var10000 = HONG_SHENG;
         case XIAN_HUAN -> var10000 = SHI_ZHU;
         case SHI_ZHU -> var10000 = XIAN_HUAN;
         case PING_XI -> var10000 = HAN_MANG;
         case HAN_MANG -> var10000 = PING_XI;
         default -> var10000 = null;
      }

      return var10000;
   }

   public static SpiritImprint fromId(String id) {
      if (id == null) {
         return null;
      } else {
         for(SpiritImprint im : values()) {
            if (im.id.equals(id)) {
               return im;
            }
         }

         return null;
      }
   }
}
