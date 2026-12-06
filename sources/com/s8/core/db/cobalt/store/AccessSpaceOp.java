package com.s8.core.db.cobalt.store;

import java.util.concurrent.CompletableFuture;

import com.s8.api.S8;
import com.s8.api.flow.S8User;
import com.s8.api.flow.space.AccessSpaceS8Request;
import com.s8.api.flow.space.AccessSpaceS8Response;
import com.s8.api.flow.space.SpaceS8Status;
import com.s8.api.log.S8LogEntryNature;
import com.s8.core.arch.silicon.async.MthProfile;
import com.s8.core.arch.titanium.databases.RequestDbMgOperation;
import com.s8.core.arch.titanium.handlers.h3.ConsumeResourceMgAsyncTask;
import com.s8.core.db.cobalt.entry.MgSpaceHandler;

/**
 * 
 * @author pierreconvert
 *
 */
class AccessSpaceOp extends RequestDbMgOperation<SpaceMgStore> {




	/**
	 * space-handler
	 */
	public final SpaceMgDatabase spaceDbHandler;



	/**
	 * space-id
	 */
	public final AccessSpaceS8Request request;


	public final CompletableFuture<AccessSpaceS8Response> future;

	/**
	 * 
	 * @param handler
	 * @param onProcessed
	 * @param onFailed
	 */
	public AccessSpaceOp(long timestamp, S8User initiator, SpaceMgDatabase handler, AccessSpaceS8Request request, 
			CompletableFuture<AccessSpaceS8Response> future) {
		super(timestamp, initiator);
		this.spaceDbHandler = handler;
		this.request = request;
		this.future = future;
	}


	@Override
	public SpaceMgDatabase getHandler() {
		return spaceDbHandler;
	}


	@Override
	public ConsumeResourceMgAsyncTask<SpaceMgStore> createAsyncTask() {
		return new ConsumeResourceMgAsyncTask<SpaceMgStore>(spaceDbHandler) {


			@Override
			public MthProfile profile() { 
				return MthProfile.IO_SSD; 
			}

			@Override
			public String describe() {
				return "ACCESS-EXPOSURE on "+handler.getName()+ " repository";
			}

			@Override
			public boolean consumeResource(SpaceMgStore store) {

				try {
					MgSpaceHandler spaceHandler = store.getSpaceHandler(request.spaceId);


					if(spaceHandler != null) {
						/* exit point 1 -> continue */
						spaceHandler.accessSpace(timeStamp, initiator, request, future);
					}
					else {

						/* exit point 2 -> soft fail */
						future.complete(new AccessSpaceS8Response(SpaceS8Status.SPACE_DOES_NOT_EXIST, 0x00L));

					}

				}
				catch(Exception exception) {
					/* exit point 3 -> hard fail */
					S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
					exception.printStackTrace();
					future.complete(new AccessSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}
				catch(Error error) {
					/* exit point 3 -> hard fail */
					S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, error.getMessage(), S8.LOG.format(error));
					error.printStackTrace();
					future.complete(new AccessSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}


				/* no new space created */
				return false;
			}


			@Override
			public void onExceptionOccured(Exception exception) {
				S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
				exception.printStackTrace();
				future.complete(new AccessSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
			}

		};
	}

}
