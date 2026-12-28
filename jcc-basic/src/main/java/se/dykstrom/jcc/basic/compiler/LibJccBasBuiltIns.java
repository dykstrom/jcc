/*
 * Copyright (C) 2017 Johan Dykstrom
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.dykstrom.jcc.basic.compiler;

import se.dykstrom.jcc.common.functions.*;
import se.dykstrom.jcc.common.types.*;
import se.dykstrom.jcc.common.types.Void;

import java.util.List;

/**
 * This class defines library function that are implemented in the JCC BASIC standard library libjccbas.
 * <p>
 * Libjccbas function constants are prefixed with the string "JF".
 */
public final class LibJccBasBuiltIns {

    public static final Function JF_ADD_STR_STR = new LibraryFunction(".add", List.of(Str.INSTANCE, Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_add_str_str"));
    public static final Function JF_CHR_I64 = new LibraryFunction(".chr$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_chr_i64"));
    public static final Function JF_COMMAND = new LibraryFunction(".command$", List.of(), Str.INSTANCE, new ExternalFunction("bas_command"));
    public static final Function JF_CSRLIN = new LibraryFunction(".csrlin", List.of(), I64.INSTANCE, new ExternalFunction("bas_csrlin"));
    public static final Function JF_CVL_STR = new LibraryFunction(".cvl", List.of(Str.INSTANCE), I32.INSTANCE, new ExternalFunction("bas_cvl_str"));
    public static final Function JF_CVD_STR = new LibraryFunction(".cvd", List.of(Str.INSTANCE), F64.INSTANCE, new ExternalFunction("bas_cvd_str"));
    public static final Function JF_CVI_STR = new LibraryFunction(".cvi", List.of(Str.INSTANCE), I64.INSTANCE, new ExternalFunction("bas_cvi_str"));
    public static final Function JF_CVS_STR = new LibraryFunction(".cvs", List.of(Str.INSTANCE), F32.INSTANCE, new ExternalFunction("bas_cvs_str"));
    public static final Function JF_DATE = new LibraryFunction(".date$", List.of(), Str.INSTANCE, new ExternalFunction("bas_date"));
    public static final Function JF_GOSUB_POP = new LibraryFunction(".gosub_pop", List.of(), Ptr.INSTANCE, new ExternalFunction("bas_gosub_pop"));
    public static final Function JF_GOSUB_PUSH_PTR = new LibraryFunction(".gosub_push", List.of(Ptr.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_gosub_push"));
    public static final Function JF_HEX_I32 = new LibraryFunction(".hex$", List.of(I32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_hex_i32"));
    public static final Function JF_HEX_I64 = new LibraryFunction(".hex$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_hex_i64"));
    public static final Function JF_INIT_COMMAND_LINE = new LibraryFunction(".init_command_line", List.of(I32.INSTANCE, Ptr.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_init_command_line"));
    public static final Function JF_INKEY = new LibraryFunction(".inkey$", List.of(), Str.INSTANCE, new ExternalFunction("bas_inkey"));
    public static final Function JF_INSTR_I64_STR_STR = new LibraryFunction(".instr", List.of(I64.INSTANCE, Str.INSTANCE, Str.INSTANCE), I64.INSTANCE, new ExternalFunction("bas_instr_i64_str_str"));
    public static final Function JF_INSTR_STR_STR = new LibraryFunction(".instr", List.of(Str.INSTANCE, Str.INSTANCE), I64.INSTANCE, new ExternalFunction("bas_instr_str_str"));
    public static final Function JF_LCASE_STR = new LibraryFunction(".lcase$", List.of(Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_lcase_str"));
    public static final Function JF_LEFT_STR_I64 = new LibraryFunction(".left$", List.of(Str.INSTANCE, I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_left_str_i64"));
    public static final Function JF_LSET = new LibraryFunction(".lset", List.of(Ptr.INSTANCE, I64.INSTANCE, Str.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_lset"));
    public static final Function JF_LTRIM_STR = new LibraryFunction(".ltrim$", List.of(Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_ltrim_str"));
    public static final Function JF_MID_SET = new LibraryFunction(".mid_set", List.of(Ptr.INSTANCE, I64.INSTANCE, I64.INSTANCE, I64.INSTANCE, Str.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_mid_set"));
    public static final Function JF_MID_STR_I64 = new LibraryFunction(".mid$", List.of(Str.INSTANCE, I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mid_str_i64"));
    public static final Function JF_MID_STR_I64_I64 = new LibraryFunction(".mid$", List.of(Str.INSTANCE, I64.INSTANCE, I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mid_str_i64_i64"));
    public static final Function JF_MKD_F64 = new LibraryFunction(".mkd$", List.of(F64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mkd_f64"));
    public static final Function JF_MKI_I64 = new LibraryFunction(".mki$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mki_i64"));
    public static final Function JF_MKL_I32 = new LibraryFunction(".mkl$", List.of(I32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mkl_i32"));
    public static final Function JF_MKS_F32 = new LibraryFunction(".mks$", List.of(F32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_mks_f32"));
    public static final Function JF_OCT_I32 = new LibraryFunction(".oct$", List.of(I32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_oct_i32"));
    public static final Function JF_OCT_I64 = new LibraryFunction(".oct$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_oct_i64"));
    public static final Function JF_POS_I64 = new LibraryFunction(".pos", List.of(I64.INSTANCE), I64.INSTANCE, new ExternalFunction("bas_pos_i64"));
    public static final Function JF_RANDOMIZE_F64 = new LibraryFunction(".randomize", List.of(F64.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_randomize_f64"));
    public static final Function JF_READ_LINE = new LibraryFunction(".read_line", List.of(), Str.INSTANCE, new ExternalFunction("bas_read_line"));
    public static final Function JF_RIGHT_STR_I64 = new LibraryFunction(".right$", List.of(Str.INSTANCE, I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_right_str_i64"));
    public static final Function JF_RND = new LibraryFunction(".rnd", List.of(), F32.INSTANCE, new ExternalFunction("bas_rnd"));
    public static final Function JF_RND_F32 = new LibraryFunction(".rnd", List.of(F32.INSTANCE), F32.INSTANCE, new ExternalFunction("bas_rnd_f32"));
    public static final Function JF_RSET = new LibraryFunction(".rset", List.of(Ptr.INSTANCE, I64.INSTANCE, Str.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_rset"));
    public static final Function JF_RTRIM_STR = new LibraryFunction(".rtrim$", List.of(Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_rtrim_str"));
    public static final Function JF_SLEEP_F64 = new LibraryFunction(".sleep", List.of(F64.INSTANCE), Void.INSTANCE, new ExternalFunction("bas_sleep_f64"));
    public static final Function JF_SPACE_I64 = new LibraryFunction(".space$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_space_i64"));
    public static final Function JF_STRING_I64_I64 = new LibraryFunction(".string$", List.of(I64.INSTANCE, I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_string_i64_i64"));
    public static final Function JF_STRING_I64_STR = new LibraryFunction(".string$", List.of(I64.INSTANCE, Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_string_i64_str"));
    public static final Function JF_STR_F32 = new LibraryFunction(".str$", List.of(F32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_str_f32"));
    public static final Function JF_STR_F64 = new LibraryFunction(".str$", List.of(F64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_str_f64"));
    public static final Function JF_STR_I32 = new LibraryFunction(".str$", List.of(I32.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_str_i32"));
    public static final Function JF_STR_I64 = new LibraryFunction(".str$", List.of(I64.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_str_i64"));
    public static final Function JF_TIME = new LibraryFunction(".time$", List.of(), Str.INSTANCE, new ExternalFunction("bas_time"));
    public static final Function JF_TIMER = new LibraryFunction(".timer", List.of(), F32.INSTANCE, new ExternalFunction("bas_timer"));
    public static final Function JF_UCASE_STR = new LibraryFunction(".ucase$", List.of(Str.INSTANCE), Str.INSTANCE, new ExternalFunction("bas_ucase_str"));

    private LibJccBasBuiltIns() { }
}
