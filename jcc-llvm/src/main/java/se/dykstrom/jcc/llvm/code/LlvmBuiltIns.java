/*
 * Copyright (C) 2025 Johan Dykstrom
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

package se.dykstrom.jcc.llvm.code;

import se.dykstrom.jcc.common.functions.ExternalFunction;
import se.dykstrom.jcc.common.functions.Function;
import se.dykstrom.jcc.common.functions.LibraryFunction;
import se.dykstrom.jcc.common.types.*;

import java.math.RoundingMode;
import java.util.List;

/**
 * This class defines library function that are implemented as LLVM intrinsics.
 * <p>
 * LLVM function constants are prefixed with the string "LF".
 */
public final class LlvmBuiltIns {

    private static final String NONE = "N/A";

    public static final Function LF_ABS_F32 = create(".abs", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.fabs.f32");
    public static final Function LF_ABS_F64 = create(".abs", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.fabs.f64");
    public static final Function LF_ABS_I32 = create(".abs", List.of(I32.INSTANCE, Bool.INSTANCE), I32.INSTANCE, "llvm.abs.i32");
    public static final Function LF_ABS_I64 = create(".abs", List.of(I64.INSTANCE, Bool.INSTANCE), I64.INSTANCE, "llvm.abs.i64");
    public static final Function LF_ABS_I128 = create(".abs", List.of(I128.INSTANCE, Bool.INSTANCE), I128.INSTANCE, "llvm.abs.i128");
    public static final Function LF_ATAN_F32 = create(".atan", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.atan.f32");
    public static final Function LF_ATAN_F64 = create(".atan", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.atan.f64");
    public static final Function LF_CEIL_F32 = create(".ceil", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.ceil.f32");
    public static final Function LF_CEIL_F64 = create(".ceil", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.ceil.f64");
    public static final Function LF_COS_F32 = create(".cos", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.cos.f32");
    public static final Function LF_COS_F64 = create(".cos", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.cos.f64");
    public static final Function LF_EXP_F32 = create(".exp", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.exp.f32");
    public static final Function LF_EXP_F64 = create(".exp", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.exp.f64");
    public static final Function LF_EXP2_F32 = create(".exp2", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.exp2.f32");
    public static final Function LF_EXP2_F64 = create(".exp2", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.exp2.f64");
    public static final Function LF_FLOOR_F32 = create(".floor", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.floor.f32");
    public static final Function LF_FLOOR_F64 = create(".floor", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.floor.f64");
    public static final Function LF_FMA_F32 = create(".fma", List.of(F32.INSTANCE, F32.INSTANCE, F32.INSTANCE), F32.INSTANCE, "llvm.fma.f32");
    public static final Function LF_FMA_F64 = create(".fma", List.of(F64.INSTANCE, F64.INSTANCE, F64.INSTANCE), F64.INSTANCE, "llvm.fma.f64");
    public static final Function LF_FMULADD_F32 = create(".fmuladd", List.of(F32.INSTANCE, F32.INSTANCE, F32.INSTANCE), F32.INSTANCE, "llvm.fmuladd.f32");
    public static final Function LF_FMULADD_F64 = create(".fmuladd", List.of(F64.INSTANCE, F64.INSTANCE, F64.INSTANCE), F64.INSTANCE, "llvm.fmuladd.f64");
    public static final Function LF_LOG_F32 = create(".log", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.log.f32");
    public static final Function LF_LOG_F64 = create(".log", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.log.f64");
    public static final Function LF_LOG2_F32 = create(".log2", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.log2.f32");
    public static final Function LF_LOG2_F64 = create(".log2", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.log2.f64");
    public static final Function LF_LOG10_F32 = create(".log10", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.log10.f32");
    public static final Function LF_LOG10_F64 = create(".log10", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.log10.f64");
    public static final Function LF_POW_F32_F32 = create(".pow", List.of(F32.INSTANCE, F32.INSTANCE), F32.INSTANCE, "llvm.pow.f32");
    public static final Function LF_POW_F64_F64 = create(".pow", List.of(F64.INSTANCE, F64.INSTANCE), F64.INSTANCE, "llvm.pow.f64");
    public static final Function LF_ROUND_F32 = create(".round", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.round.f32");
    public static final Function LF_ROUND_F64 = create(".round", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.round.f64");
    public static final Function LF_ROUNDEVEN_F32 = create(".roundeven", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.roundeven.f32");
    public static final Function LF_ROUNDEVEN_F64 = create(".roundeven", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.roundeven.f64");
    public static final Function LF_SIN_F32 = create(".sin", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.sin.f32");
    public static final Function LF_SIN_F64 = create(".sin", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.sin.f64");
    public static final Function LF_SQRT_F32 = create(".sqrt", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.sqrt.f32");
    public static final Function LF_SQRT_F64 = create(".sqrt", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.sqrt.f64");
    public static final Function LF_TAN_F32 = create(".tan", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.tan.f32");
    public static final Function LF_TAN_F64 = create(".tan", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.tan.f64");
    public static final Function LF_TRUNC_F32 = create(".trunc", List.of(F32.INSTANCE), F32.INSTANCE, "llvm.trunc.f32");
    public static final Function LF_TRUNC_F64 = create(".trunc", List.of(F64.INSTANCE), F64.INSTANCE, "llvm.trunc.f64");
    public static final Function LF_MAX_F32_F32 = create(".max", List.of(F32.INSTANCE, F32.INSTANCE), F32.INSTANCE, "llvm.maximum.f32");
    public static final Function LF_MAX_F64_F64 = create(".max", List.of(F64.INSTANCE, F64.INSTANCE), F64.INSTANCE, "llvm.maximum.f64");
    public static final Function LF_MAX_I32_I32 = create(".max", List.of(I32.INSTANCE, I32.INSTANCE), I32.INSTANCE, "llvm.smax.i32");
    public static final Function LF_MAX_I64_I64 = create(".max", List.of(I64.INSTANCE, I64.INSTANCE), I64.INSTANCE, "llvm.smax.i64");
    public static final Function LF_MAX_I128_I128 = create(".max", List.of(I128.INSTANCE, I128.INSTANCE), I128.INSTANCE, "llvm.smax.i128");
    public static final Function LF_MIN_F32_F32 = create(".min", List.of(F32.INSTANCE, F32.INSTANCE), F32.INSTANCE, "llvm.minimum.f32");
    public static final Function LF_MIN_F64_F64 = create(".min", List.of(F64.INSTANCE, F64.INSTANCE), F64.INSTANCE, "llvm.minimum.f64");
    public static final Function LF_MIN_I32_I32 = create(".min", List.of(I32.INSTANCE, I32.INSTANCE), I32.INSTANCE, "llvm.smin.i32");
    public static final Function LF_MIN_I64_I64 = create(".min", List.of(I64.INSTANCE, I64.INSTANCE), I64.INSTANCE, "llvm.smin.i64");
    public static final Function LF_MIN_I128_I128 = create(".min", List.of(I128.INSTANCE, I128.INSTANCE), I128.INSTANCE, "llvm.smin.i128");

    /**
     * Returns the intrinsic that rounds a float of the given type to an integer value, using the
     * given rounding mode.
     *
     * @throws IllegalArgumentException If there is no intrinsic for the rounding mode.
     */
    public static Function round(final RoundingMode mode, final Type type) {
        final List<Function> f32AndF64 = switch (mode) {
            case HALF_EVEN -> List.of(LF_ROUNDEVEN_F32, LF_ROUNDEVEN_F64);
            case HALF_UP -> List.of(LF_ROUND_F32, LF_ROUND_F64);
            case FLOOR -> List.of(LF_FLOOR_F32, LF_FLOOR_F64);
            case CEILING -> List.of(LF_CEIL_F32, LF_CEIL_F64);
            case DOWN -> List.of(LF_TRUNC_F32, LF_TRUNC_F64);
            default -> throw new IllegalArgumentException("unsupported rounding mode: " + mode);
        };
        return f32AndF64.get(type instanceof F32 ? 0 : 1);
    }

    private static LibraryFunction create(final String name, 
                                          final List<Type> argTypes, 
                                          final Type returnType, 
                                          final String externalName) {
        return new LibraryFunction(name, argTypes, returnType, new ExternalFunction(externalName));
    }

    private LlvmBuiltIns() { }
}
