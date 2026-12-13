package uz.unnarsx.cherrygram.helpers;
import java.util.*;
public final class ExtraCountryResolverTest {
    static int count;
    static List<String[]> rows = Arrays.asList(
        new String[]{"1","CA","Canada"},new String[]{"1","US","United States"},
        new String[]{"1242","BS","Bahamas"},new String[]{"7","RU","Russia"},
        new String[]{"7","KZ","Kazakhstan"},new String[]{"599","BQ","Caribbean Netherlands"},
        new String[]{"599","CW","Curacao"},new String[]{"964","IQ","Iraq"});
    static void check(String phone,String iso) {
        String[] row=ExtraCountryResolver.resolve(phone,rows);
        if(!Objects.equals(iso,row==null?null:row[1]))throw new AssertionError(phone+" -> "+(row==null?null:row[1]));count++;
    }
    public static void main(String[] args) {
        check(null,null);check("",null);check(" + () ",null);check("+999000",null);
        check("+964 (780) 123-4567","IQ");check("+1 242 5551234","BS");
        check("+1 212 5551234","US");check("+7 6001234567","KZ");
        check("+7 7001234567","KZ");check("+7 9001234567","RU");
        check("7","RU");check("5999","CW");check("5993","BQ");check("599","BQ");
        if(ExtraCountryResolver.resolve("123",Collections.emptyList())!=null)throw new AssertionError();count++;
        if(ExtraCountryResolver.resolve("123",null)!=null)throw new AssertionError();count++;
        if(ExtraCountryResolver.resolve("123",Arrays.asList(new String[]{""},new String[]{"","XX","bad"}))!=null)throw new AssertionError();count++;
        System.out.println("PASS "+count+" Extra country-resolution assertions");
    }
}
