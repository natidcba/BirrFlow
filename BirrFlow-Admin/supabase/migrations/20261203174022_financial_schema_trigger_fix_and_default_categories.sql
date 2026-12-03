-- Fix the shared updated_at trigger: only transactions have sync_version.
create or replace function public.set_updated_at()
returns trigger language plpgsql set search_path=public as $$
begin new.updated_at=now(); return new; end; $$;
create or replace function public.set_transaction_updated_at()
returns trigger language plpgsql set search_path=public as $$
begin new.updated_at=now(); new.sync_version=old.sync_version+1; return new; end; $$;
drop trigger if exists transactions_set_updated_at on public.transactions;
create trigger transactions_set_updated_at before update on public.transactions
for each row execute function public.set_transaction_updated_at();

insert into public.categories(system_key,name,name_am,emoji,color_hex,type,sort_order) values
('food','Food & drink','ምግብ እና መጠጥ','🍽️',4294942531,'EXPENSE',0),
('transport','Transport','ትራንስፖርት','🚕',4282223615,'EXPENSE',1),
('airtime','Airtime & data','ኤርታይም እና ዳታ','📶',4281258935,'EXPENSE',2),
('utilities','Bills & utilities','ሂሳቦች እና መገልገያ','💡',4294296657,'EXPENSE',3),
('rent','Rent','ቤት ኪራይ','🏠',4287331583,'EXPENSE',4),
('health','Health','ጤና','💊',4294929291,'EXPENSE',5),
('education','Education','ትምህርት','🎓',4284277222,'EXPENSE',6),
('shopping','Shopping','ግብይት','🛍️',4293877160,'EXPENSE',7),
('family','Family & gifts','ቤተሰብ እና ስጦታ','🎁',4294934198,'EXPENSE',8),
('entertainment','Fun & leisure','መዝናኛ','🎬',4290010367,'EXPENSE',9),
('business_cost','Business costs','የንግድ ወጪ','📦',4288405853,'EXPENSE',10),
('other_out','Other','ሌላ','✨',4287140512,'EXPENSE',11),
('salary','Salary','ደመወዝ','💼',4281263782,'INCOME',12),
('sales','Business sales','የንግድ ሽያጭ','🧾',4281778805,'INCOME',13),
('gift_in','Gift received','የተቀበሉት ስጦታ','🎉',4294296657,'INCOME',14),
('other_in','Other income','ሌላ ገቢ','💰',4284277222,'INCOME',15)
on conflict(system_key) where user_id is null do nothing;
