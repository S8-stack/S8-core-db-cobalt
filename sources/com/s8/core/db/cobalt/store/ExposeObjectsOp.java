package com.s8.core.db.cobalt.store;

import java.util.concurrent.CompletableFuture;

import com.s8.api.S8;
import com.s8.api.flow.S8User;
import com.s8.api.flow.space.ExposeSpaceS8Request;
import com.s8.api.flow.space.ExposeSpaceS8Response;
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
class ExposeObjectsOp extends RequestDbMgOperation<SpaceMgStore> {

	/**
	 * 
	 */
	public final SpaceMgDatabase spaceDbHandler;


	public final ExposeSpaceS8Request request;
	
	
	public final CompletableFuture<ExposeSpaceS8Response> future;



	/**
	 * 
	 * @param branchHandler
	 * @param onSucceed
	 * @param onFailed
	 */
	public ExposeObjectsOp(long timestamp, S8User initiator, SpaceMgDatabase spaceHandler, ExposeSpaceS8Request request,
			CompletableFuture<ExposeSpaceS8Response> future) {
		super(timestamp, initiator);
		this.spaceDbHandler = spaceHandler;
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
				return MthProfile.FX0; 
			}

			@Override
			public String describe() {
				return "ACCESS-EXPOSURE on "+spaceDbHandler.getName()+ " repository";
			}

			@Override
			public boolean consumeResource(SpaceMgStore store) {

				try {
					MgSpaceHandler spaceHandler = store.getSpaceHandler(request.spaceId);
					if(spaceHandler != null) {
						
						spaceHandler.exposeObjects(timeStamp, initiator, request, future);

						/* not change in the db itself, despite space will be modified */
						return false;
					}
					else {
						
						future.complete(new ExposeSpaceS8Response(SpaceS8Status.SPACE_DOES_NOT_EXIST, 0x0));
						
						return false;
					}
				}
				catch (Exception exception) {
					S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
					exception.printStackTrace();
					future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					/* not change in the db itself */
					return false;
				}
				catch(Error error) {
					/* exit point 3 -> hard fail */
					S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, error.getMessage(), S8.LOG.format(error));
					error.printStackTrace();
					future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}
			}

			
			@Override
			public void onExceptionOccured(Exception exception) {
				S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
				exception.printStackTrace();
				future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
			}

		};
	}

}
