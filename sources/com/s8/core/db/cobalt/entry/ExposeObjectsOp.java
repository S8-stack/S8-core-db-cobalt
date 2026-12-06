package com.s8.core.db.cobalt.entry;

import java.util.concurrent.CompletableFuture;

import com.s8.api.S8;
import com.s8.api.exceptions.S8IOException;
import com.s8.api.flow.S8User;
import com.s8.api.flow.space.ExposeSpaceS8Request;
import com.s8.api.flow.space.ExposeSpaceS8Response;
import com.s8.api.flow.space.SpaceS8Options;
import com.s8.api.flow.space.SpaceS8Status;
import com.s8.api.log.S8LogEntryNature;
import com.s8.bohr.io.lithium.branches.LiBranch;
import com.s8.core.arch.silicon.async.MthProfile;
import com.s8.core.arch.titanium.databases.RequestDbMgOperation;
import com.s8.core.arch.titanium.handlers.h3.ConsumeResourceMgAsyncTask;

/**
 * 
 * @author pierreconvert
 *
 */
class ExposeObjectsOp extends RequestDbMgOperation<LiBranch> {




	/**
	 * 
	 */
	public final MgSpaceHandler spaceHandler;


	public final ExposeSpaceS8Request request;


	public final CompletableFuture<ExposeSpaceS8Response> future;





	/**
	 * 
	 * @param branchHandler
	 * @param onSucceed
	 * @param onFailed
	 */
	public ExposeObjectsOp(long timestamp, S8User initiator, MgSpaceHandler spaceHandler, ExposeSpaceS8Request request, 
			CompletableFuture<ExposeSpaceS8Response> future) {
		super(timestamp, initiator);
		this.spaceHandler = spaceHandler;
		this.request = request;
		this.future = future;
	}


	@Override
	public MgSpaceHandler getHandler() {
		return spaceHandler;
	}


	@Override
	public ConsumeResourceMgAsyncTask<LiBranch> createAsyncTask() {
		return new ConsumeResourceMgAsyncTask<LiBranch>(spaceHandler) {

			@Override
			public MthProfile profile() { 
				return MthProfile.FX0; 
			}

			@Override
			public String describe() {
				return "CLONE-HEAD on "+spaceHandler.getIdentifier()+" branch of "+spaceHandler.getName()+ " repository";
			}

			@Override
			public boolean consumeResource(LiBranch branch) {

				/* ranges */
				try {
					if(request.exposure != null) {
						int range = request.exposure.length;
						for(int slot = 0; slot < range; slot++) {
							branch.expose(slot, request.exposure[slot]);
						}	
					}


					future.complete(new ExposeSpaceS8Response(SpaceS8Status.OK, 0x0L));

					boolean writeChangesImmediatelyAfter = (request.options & SpaceS8Options.WRITE_CHANGES_IMMEDIATELY_AFTER) != 0x00;

					if(writeChangesImmediatelyAfter) {
						handler.save();
					}

					return true;

				}
				catch (S8IOException exception) {
					S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
					exception.printStackTrace();
					future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}
				catch(Exception exception) {
					S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
					exception.printStackTrace();
					future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}
				catch(Error error) {
					S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, error.getMessage(), S8.LOG.format(error));
					error.printStackTrace();
					future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
					return false;
				}
			}


			@Override
			public void onExceptionOccured(Exception exception) {
				S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
				exception.printStackTrace();
				future.complete(new ExposeSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
			}
		};
	}


}
