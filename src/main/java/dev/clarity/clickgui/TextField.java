package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;

public final class TextField {
    public String text = "";
    public int caret = 0;
    public boolean allSelected = false;
    public final int maxLen;
    public boolean masked = false;

    public String shown() {
        return this.masked ? "•".repeat(this.text.length()) : this.text;
    }

    public static String maskPreview(String string) {
        if (string != null && !string.isEmpty()) {
            if (string.length() <= 10) {
                return "•".repeat(Math.min(10, string.length()));
            }

            String string3 = string.substring(0, 3);
            String string2 = String.valueOf(string.substring(string.length() - 4));
            String string1 = String.valueOf(string3);
            return string1 + "••••••" + string2;
        } else {
            return "";
        }
    }

    public TextField(int i) {
        this.maxLen = i;
    }

    public void set(String string) {
        this.text = string == null ? "" : string;
        this.caret = this.text.length();
        this.allSelected = false;
    }

    public void type(String string) {
        if (string != null && !string.isEmpty()) {
            if (this.allSelected) {
                this.text = "";
                this.caret = 0;
                this.allSelected = false;
            }

            StringBuilder stringBuilder = new StringBuilder();

            for (char c : string.toCharArray()) {
                if (c >= ' ' && c != 127) {
                    stringBuilder.append(c);
                }
            }

            String string4 = stringBuilder.toString();
            if (this.text.length() + string4.length() > this.maxLen) {
                string4 = string4.substring(0, Math.max(0, this.maxLen - this.text.length()));
            }

            String string5 = this.text.substring(0, this.caret);
            String string3 = String.valueOf(this.text.substring(this.caret));
            String string2 = String.valueOf(string4);
            String string1 = String.valueOf(string5);
            this.text = string1 + string2 + string3;
            this.caret = this.caret + string4.length();
        }
    }

    public boolean key(int i, boolean bl, String string) {
        switch (i) {
            case 65:
                if (bl) {
                    this.allSelected = true;
                    this.caret = this.text.length();
                    return true;
                }

                return false;
            case 86:
                if (bl && string != null) {
                    this.type(string.replace("\n", " "));
                    return true;
                }

                return false;
            case 259:
                if (this.allSelected) {
                    this.text = "";
                    this.caret = 0;
                    this.allSelected = false;
                    return true;
                } else if (this.caret == 0) {
                    return true;
                } else {
                    int j = this.caret - 1;
                    if (bl) {
                        j = this.caret;

                        while (j > 0 && this.text.charAt(j - 1) == ' ') {
                            j--;
                        }

                        while (j > 0 && this.text.charAt(j - 1) != ' ') {
                            j--;
                        }
                    }

                    String string5 = this.text.substring(0, j);
                    String string2 = String.valueOf(this.text.substring(this.caret));
                    String string1 = String.valueOf(string5);
                    this.text = string1 + string2;
                    this.caret = j;
                    return true;
                }
            case 261:
                if (this.allSelected) {
                    this.text = "";
                    this.caret = 0;
                    this.allSelected = false;
                    return true;
                }

                if (this.caret < this.text.length()) {
                    String string6 = this.text.substring(0, this.caret);
                    String string4 = String.valueOf(this.text.substring(this.caret + 1));
                    String string3 = String.valueOf(string6);
                    this.text = string3 + string4;
                }

                return true;
            case 262:
                this.caret = Math.min(this.text.length(), this.caret + 1);
                this.allSelected = false;
                return true;
            case 263:
                this.caret = Math.max(0, this.caret - 1);
                this.allSelected = false;
                return true;
            case 268:
                this.caret = 0;
                this.allSelected = false;
                return true;
            case 269:
                this.caret = this.text.length();
                this.allSelected = false;
                return true;
            default:
                return false;
        }
    }
}
