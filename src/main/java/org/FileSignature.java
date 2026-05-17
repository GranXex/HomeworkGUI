package org;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class FileSignature {

    public enum FileType {

        PDF("PDF Document","📄","#E74C3C"),
        PNG("PNG Image","🖼️","#27AE60"),
        JPEG("JPEG Image","📸","#F39C12"),
        ZIP("ZIP Archive","🗜️","#9B59B6"),
        DOCX("Word Document","📝","#2980B9"),
        XLSX("Excel Spreadsheet","📊","#16A085"),
        JAR("Java Archive","☕","#D35400"),
        MP4("MP4 Video","🎬","#8E44AD"),
        GIF("GIF Image","🎞️","#1ABC9C"),
        UNKNOWN("Unknown","❓","#7F8C8D");

        public final String displayName;
        public final String icon;
        public final String color;

        FileType(
                String displayName,
                String icon,
                String color){

            this.displayName=displayName;
            this.icon=icon;
            this.color=color;
        }
    }


    public static class DetectionResult {

        public final FileType fileType;
        public final byte[] rawBytes;
        public final String hexDump;
        public final String matchedSignature;
        public final String description;

        public DetectionResult(
                FileType fileType,
                byte[] rawBytes,
                String hexDump,
                String matchedSignature,
                String description){

            this.fileType=fileType;
            this.rawBytes=rawBytes;
            this.hexDump=hexDump;
            this.matchedSignature=matchedSignature;
            this.description=description;
        }
    }


    // Firmas binarias
    private static final byte[] SIG_PDF =
            {0x25,0x50,0x44,0x46,0x2D};

    private static final byte[] SIG_PNG =
            {(byte)0x89,0x50,0x4E,0x47,
                    0x0D,0x0A,0x1A,0x0A};

    // JPEG general
    private static final byte[] SIG_JPEG =
            {(byte)0xFF,(byte)0xD8,(byte)0xFF};

    private static final byte[] SIG_ZIP =
            {0x50,0x4B,0x03,0x04};

    private static final byte[] SIG_MP4 =
            {0x66,0x74,0x79,0x70};

    private static final byte[] SIG_GIF87 =
            {0x47,0x49,0x46,0x38,0x37,0x61};

    private static final byte[] SIG_GIF89 =
            {0x47,0x49,0x46,0x38,0x39,0x61};



    public static DetectionResult detect(byte[] fileBytes){

        if(fileBytes==null || fileBytes.length<4){

            return new DetectionResult(
                    FileType.UNKNOWN,
                    fileBytes,
                    "(empty)",
                    "N/A",
                    "Archivo demasiado pequeño"
            );
        }

        String hexDump=
                buildHexDump(fileBytes);


        // PNG
        if(startsWith(fileBytes,SIG_PNG)){

            return new DetectionResult(
                    FileType.PNG,
                    fileBytes,
                    hexDump,
                    "89 50 4E 47 0D 0A 1A 0A",
                    "Portable Network Graphics"
            );
        }


        // PDF
        if(startsWith(fileBytes,SIG_PDF)){

            return new DetectionResult(
                    FileType.PDF,
                    fileBytes,
                    hexDump,
                    "%PDF",
                    "Portable Document Format"
            );
        }


        // JPEG (.jpg y .jpeg)
        if(startsWith(fileBytes,SIG_JPEG)){

            return new DetectionResult(
                    FileType.JPEG,
                    fileBytes,
                    hexDump,
                    "FF D8 FF",
                    "JPEG image (.jpg / .jpeg)"
            );
        }


        // ZIP
        if(startsWith(fileBytes,SIG_ZIP)){

            String type=
                    classifyZip(fileBytes);

            FileType fileType;

            switch(type){

                case "DOCX":
                    fileType=FileType.DOCX;
                    break;

                case "XLSX":
                    fileType=FileType.XLSX;
                    break;

                case "JAR":
                    fileType=FileType.JAR;
                    break;

                default:
                    fileType=FileType.ZIP;
            }

            return new DetectionResult(
                    fileType,
                    fileBytes,
                    hexDump,
                    "50 4B 03 04",
                    "ZIP based file"
            );
        }


        // MP4
        if(fileBytes.length>=8){

            byte[] offset=
                    Arrays.copyOfRange(
                            fileBytes,
                            4,
                            8);

            if(Arrays.equals(
                    offset,
                    SIG_MP4)){

                return new DetectionResult(
                        FileType.MP4,
                        fileBytes,
                        hexDump,
                        "66 74 79 70",
                        "MP4 Video"
                );
            }
        }


        // GIF
        if(startsWith(fileBytes,SIG_GIF87)
                || startsWith(fileBytes,SIG_GIF89)){

            return new DetectionResult(
                    FileType.GIF,
                    fileBytes,
                    hexDump,
                    "47 49 46 38",
                    "GIF image"
            );
        }



        return new DetectionResult(
                FileType.UNKNOWN,
                fileBytes,
                hexDump,
                "No match",
                "Firma no encontrada"
        );
    }



    private static boolean startsWith(
            byte[] data,
            byte[] signature){

        if(data.length<
                signature.length)
            return false;

        for(int i=0;
            i<signature.length;
            i++){

            if(data[i]!=
                    signature[i])
                return false;
        }

        return true;
    }



    private static String classifyZip(
            byte[] data){

        String raw=
                new String(
                        data,
                        StandardCharsets.ISO_8859_1);

        if(raw.contains("word/"))
            return "DOCX";

        if(raw.contains("xl/"))
            return "XLSX";

        if(raw.contains("META-INF"))
            return "JAR";

        return "ZIP";
    }



    public static String buildHexDump(
            byte[] data){

        StringBuilder sb=
                new StringBuilder();

        int max=
                Math.min(
                        data.length,
                        64);

        for(int i=0;
            i<max;
            i++){

            sb.append(
                    String.format(
                            "%02X ",
                            data[i]));

            if((i+1)%16==0)
                sb.append("\n");
        }

        return sb.toString();
    }



    public static List<String[]>
    getSignatureTable(){

        return List.of(

                new String[]{
                        "PDF",
                        "25 50 44 46 2D",
                        "0",
                        "%PDF"
                },

                new String[]{
                        "PNG",
                        "89 50 4E 47",
                        "0",
                        "PNG"
                },

                new String[]{
                        "JPEG",
                        "FF D8 FF",
                        "0",
                        "JPEG"
                },

                new String[]{
                        "ZIP",
                        "50 4B 03 04",
                        "0",
                        "PK"
                },

                new String[]{
                        "MP4",
                        "66 74 79 70",
                        "4",
                        "ftyp"
                },

                new String[]{
                        "GIF",
                        "47 49 46 38",
                        "0",
                        "GIF"
                }
        );
    }

}