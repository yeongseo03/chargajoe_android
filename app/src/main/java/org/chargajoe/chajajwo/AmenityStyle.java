package org.chargajoe.chajajwo;

final class AmenityStyle {
    static int color(String kind){switch(kind){case "약국":case "건강·의료":return 0xFFA43F5B;case "편의점":return 0xFF32699C;case "카페":return 0xFF89613A;default:return 0xFF006F58;}}
    static int icon(String kind){switch(kind){case "약국":case "건강·의료":return R.drawable.ic_pharmacy;case "편의점":return R.drawable.ic_shopping_bag;case "카페":return R.drawable.ic_cafe;case "식당":return R.drawable.ic_utensils;default:return R.drawable.ic_grid_2x2;}}
    static int wash(String kind){return color(kind)&0xFFFFFF|0x17000000;}
}
