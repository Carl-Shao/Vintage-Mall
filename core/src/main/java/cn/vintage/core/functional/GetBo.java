//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.core.functional;

import java.util.Optional;

@FunctionalInterface
public interface GetBo<B, P>{
    B getBo(P po, Optional<String> redisKey);
}
