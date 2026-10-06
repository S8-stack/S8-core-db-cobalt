package com.s8.core.db.cobalt;

import com.s8.api.S8;
import com.s8.api.meta.S8Module;

/**
 * 
 */
public class S8CoreDbCobalt {

	public final static S8Module MODULE = S8.MODULE_FACTORY.create("S8/S8-core-db-cobalt", S8CoreDbCobalt.class, _ -> {
		//params.setWebSources("S8-core-bohr-atom");
	});
}
